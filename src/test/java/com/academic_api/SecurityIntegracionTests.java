package com.academic_api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.academic_api.identidad.domain.Rol;
import com.academic_api.identidad.infrastructure.persistence.UsuarioJpaEntity;
import com.academic_api.identidad.infrastructure.persistence.UsuarioRepository;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegracionTests {
    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine")
            .withDatabaseName("academic_security_test")
            .withUsername("test_user")
            .withPassword("test_password");

    @DynamicPropertySource
    static void configurarPostgres(DynamicPropertyRegistry propiedades) {
        propiedades.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        propiedades.add("spring.datasource.username", POSTGRES::getUsername);
        propiedades.add("spring.datasource.password", POSTGRES::getPassword);
        propiedades.add("auth.jwt.secret", () -> "test-secret-with-at-least-32-bytes-long");
        propiedades.add("auth.jwt.issuer", () -> "academic-api-security-test");
    }

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtEncoder jwtEncoder;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void prepararUsuarios() {
        usuarios.deleteAll();
        usuarios.save(new UsuarioJpaEntity("admin", encoder.encode("admin-pass"), Rol.ADMINISTRADOR, true));
        usuarios.save(new UsuarioJpaEntity("consulta", encoder.encode("consulta-pass"), Rol.CONSULTA, true));
        usuarios.save(new UsuarioJpaEntity("deshabilitado", encoder.encode("disabled-pass"), Rol.ADMINISTRADOR, false));
    }

    @Test
    void healthEsPublicoYNoExponeDetalles() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"UP\"}"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void otrosEndpointsActuatorNoEstanExpuestos() throws Exception {
        mvc.perform(get("/actuator/info")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/info").header("Authorization", "Bearer " + token("admin", "ADMINISTRADOR", List.of("courses:write"))))
                .andExpect(status().isNotFound());
        mvc.perform(get("/actuator/env").header("Authorization", "Bearer " + token("admin", "ADMINISTRADOR", List.of("courses:write"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthConservaCorrelacionYLasRespuestas401Y403Tambien() throws Exception {
        mvc.perform(get("/actuator/health").header("X-Correlation-Id", "prueba-e5-001"))
                .andExpect(header().string("X-Correlation-Id", "prueba-e5-001"));
        mvc.perform(get("/api/students/1/courses"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Correlation-Id"));
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("consulta", "CONSULTA", List.of("courses:read")))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isForbidden())
                .andExpect(header().exists("X-Correlation-Id"));
    }

    @Test
    void loginValidoEmiteJwtFirmado() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"admin\",\"contrasena\":\"admin-pass\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    void loginRechazaCredencialesInvalidasConProblemDetails() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"admin\",\"contrasena\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginRechazaUsuarioInexistenteSinRevelarLaCausa() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"no-existe\",\"contrasena\":\"cualquiera\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Las credenciales no son válidas."));
    }

    @Test
    void loginRechazaUsuarioDeshabilitado() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"deshabilitado\",\"contrasena\":\"disabled-pass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearCursoSinTokenDevuelve401() throws Exception {
        mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void crearCursoConTokenInvalidoDevuelve401() throws Exception {
        mvc.perform(post("/api/courses").header("Authorization", "Bearer no-es-un-jwt")
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void crearCursoConFirmaDeOtraClaveDevuelve401() throws Exception {
        var otraClave = new SecretKeySpec("different-test-secret-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var otroEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(otraClave));
        var ahora = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("academic-api-security-test").subject("admin")
                .issuedAt(ahora).expiresAt(ahora.plusSeconds(900))
                .claim("permissions", List.of("courses:write")).build();
        var token = otroEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearCursoConTokenSinExpiracionDevuelve401() throws Exception {
        var claims = JwtClaimsSet.builder().issuer("academic-api-security-test").subject("admin")
                .issuedAt(Instant.now()).claim("permissions", List.of("courses:write")).build();
        var token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearCursoComoConsultaDevuelve403() throws Exception {
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("consulta", "CONSULTA", List.of("courses:read")))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void rolAdministradorSinPermisoEsRechazado() throws Exception {
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("admin", "ADMINISTRADOR", List.of("courses:read")))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isForbidden());
    }

    @Test
    void permisoCoursesWriteAutorizaIndependientementeDelRol() throws Exception {
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("operador", "CONSULTA", List.of("courses:write")))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isCreated());
    }

    @Test
    void tokenExpiradoYEmisorIncorrectoDevuelven401() throws Exception {
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("admin", "ADMINISTRADOR", List.of("courses:write"), Instant.now().minusSeconds(900), "academic-api-security-test", Instant.now().minusSeconds(120)))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("admin", "ADMINISTRADOR", List.of("courses:write"), Instant.now().plusSeconds(900), "emisor-incorrecto"))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void solicitudesRechazadasNoModificanPostgresql() throws Exception {
        int antes = jdbc.queryForObject("select count(*) from courses", Integer.class);
        mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/courses").header("Authorization", "Bearer " + token("consulta", "CONSULTA", List.of("courses:read")))
                        .contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from courses", Integer.class)).isEqualTo(antes);
    }

    @Test
    void lasCincoRutasDeNegocioRequierenAutenticacion() throws Exception {
        mvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(
                        "{\"carne\":\"SEG-401\",\"nombre\":\"Ana\",\"correo\":\"ana@example.com\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content(curso()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/students/1/courses").contentType(MediaType.APPLICATION_JSON).content("{\"cursoId\":1}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/students/1/courses"))
                .andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/courses/NO/students")
                        .param("from", "2026-12-01").param("to", "2026-12-02"))
                .andExpect(status().isUnauthorized());
    }

    private String token(String usuario, String rol, List<String> permisos) {
        return token(usuario, rol, permisos, Instant.now().minusSeconds(1), "academic-api-security-test", Instant.now().plusSeconds(900));
    }

    private String token(String usuario, String rol, List<String> permisos, Instant expira, String emisor) {
        return token(usuario, rol, permisos, Instant.now().minusSeconds(1), emisor, expira);
    }

    private String token(String usuario, String rol, List<String> permisos, Instant emitido, String emisor, Instant expira) {
        var claims = JwtClaimsSet.builder().issuer(emisor).subject(usuario).issuedAt(emitido).expiresAt(expira)
                .claim("roles", List.of(rol)).claim("permissions", permisos).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private String curso() {
        return "{\"codigo\":\"SEC-" + System.nanoTime() + "\",\"nombre\":\"Curso seguridad\",\"capacidad\":2}";
    }
}
