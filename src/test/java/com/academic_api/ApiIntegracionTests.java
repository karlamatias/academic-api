package com.academic_api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.academic_api.inscripcion.features.consultar.ConsultarCursosEndpoint;
import com.academic_api.inscripcion.features.consultar.ConsultarCursosHandler;
import com.academic_api.inscripcion.features.consultar.ConsultarCursosQuery;
import com.academic_api.shared.errors.ManejadorGlobalExcepciones;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

//Pruebas HTTP de las cuatro features.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:academica_integracion;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ApiIntegracionTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper json;

    @Test
    void registraUnEstudiante() throws Exception {
        enviar("/api/students", estudiante(clave()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Juan Pérez"))
                .andExpect(jsonPath("$.correo").value("juan@example.com"));
    }

    @Test
    void rechazaCarneDuplicado() throws Exception {
        String cuerpo = estudiante(clave());
        enviar("/api/students", cuerpo).andExpect(status().isCreated());
        problema(enviar("/api/students", cuerpo), 409, "/api/students")
                .andExpect(jsonPath("$.detail").value("Ya existe un estudiante con ese carné."));
    }

    @Test
    void identificaLosCamposInvalidosDelEstudiante() throws Exception {
        problema(enviar("/api/students", """
                {"carne":"","nombre":"","correo":"incorrecto"}
                """), 400, "/api/students")
                .andExpect(jsonPath("$.errores[*].campo",
                        org.hamcrest.Matchers.containsInAnyOrder("carne", "nombre", "correo")));
    }

    @Test
    void registraUnCurso() throws Exception {
        enviar("/api/courses", curso(clave(), 30))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombre").value("Software Avanzado"))
                .andExpect(jsonPath("$.capacidad").value(30));
    }

    @Test
    void rechazaCodigoDuplicado() throws Exception {
        String cuerpo = curso(clave(), 30);
        enviar("/api/courses", cuerpo).andExpect(status().isCreated());
        problema(enviar("/api/courses", cuerpo), 409, "/api/courses")
                .andExpect(jsonPath("$.detail").value("Ya existe un curso con ese código."));
    }

    @Test
    void rechazaCapacidadInvalida() throws Exception {
        problema(enviar("/api/courses", curso(clave(), 0)), 400, "/api/courses")
                .andExpect(jsonPath("$.errores[0].campo").value("capacidad"));
    }

    @Test
    void asignaUnCurso() throws Exception {
        long estudianteId = registrarEstudiante();
        long cursoId = registrarCurso(2);
        asignar(estudianteId, cursoId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.estudianteId").value(estudianteId))
                .andExpect(jsonPath("$.cursoId").value(cursoId));
    }

    @Test
    void asignarDevuelve404SiElEstudianteNoExiste() throws Exception {
        long estudianteId = Long.MAX_VALUE;
        problema(asignar(estudianteId, registrarCurso(2)), 404, rutaCursos(estudianteId))
                .andExpect(jsonPath("$.detail").value("El estudiante no existe."));
    }

    @Test
    void asignarDevuelve404SiElCursoNoExiste() throws Exception {
        long estudianteId = registrarEstudiante();
        problema(asignar(estudianteId, Long.MAX_VALUE), 404, rutaCursos(estudianteId))
                .andExpect(jsonPath("$.detail").value("El curso no existe."));
    }

    @Test
    void rechazaInscripcionDuplicadaInclusoSiElCursoEstaLleno() throws Exception {
        long estudianteId = registrarEstudiante();
        long cursoId = registrarCurso(1);
        asignar(estudianteId, cursoId).andExpect(status().isCreated());
        problema(asignar(estudianteId, cursoId), 409, rutaCursos(estudianteId))
                .andExpect(jsonPath("$.detail").value("El estudiante ya está inscrito en ese curso."));
    }

    @Test
    void rechazaInscripcionSiElCursoEstaLleno() throws Exception {
        long cursoId = registrarCurso(1);
        asignar(registrarEstudiante(), cursoId).andExpect(status().isCreated());
        long estudianteId = registrarEstudiante();
        problema(asignar(estudianteId, cursoId), 409, rutaCursos(estudianteId))
                .andExpect(jsonPath("$.detail").value("El curso no tiene cupos disponibles."));
    }

    @Test
    void dosSolicitudesSimultaneasSoloOcupanUnCupo() throws Exception {
        long primeraPersona = registrarEstudiante();
        long segundaPersona = registrarEstudiante();
        long cursoId = registrarCurso(2);
        asignar(registrarEstudiante(), cursoId).andExpect(status().isCreated());
        var preparadas = new CountDownLatch(2);
        var salida = new CountDownLatch(1);

        try (var ejecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            var primera = ejecutor.submit(() -> intentarAsignacion(primeraPersona, cursoId, preparadas, salida));
            var segunda = ejecutor.submit(() -> intentarAsignacion(segundaPersona, cursoId, preparadas, salida));
            assertThat(preparadas.await(10, TimeUnit.SECONDS)).isTrue();

            salida.countDown();
            assertThat(new int[] { primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS) })
                    .containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test
    void dosRegistrosSimultaneosConElMismoCarneDevuelven201Y409() throws Exception {
        String cuerpo = estudiante(clave());
        var preparadas = new CountDownLatch(2);
        var salida = new CountDownLatch(1);
        java.util.concurrent.Callable<Integer> registrar = () -> {

            preparadas.countDown();
            assertThat(salida.await(10, TimeUnit.SECONDS)).isTrue();
            return enviar("/api/students", cuerpo).andReturn().getResponse().getStatus();
        };

        try (var ejecutor = Executors.newVirtualThreadPerTaskExecutor()) {
            var primera = ejecutor.submit(registrar);
            var segunda = ejecutor.submit(registrar);
            assertThat(preparadas.await(10, TimeUnit.SECONDS)).isTrue();

            salida.countDown();
            assertThat(new int[] { primera.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS) })
                    .containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test
    void consultaSoloLosCursosAsignados() throws Exception {
        long estudianteId = registrarEstudiante();
        long cursoId = registrarCurso(3);
        registrarCurso(4);
        asignar(estudianteId, cursoId).andExpect(status().isCreated());
        mvc.perform(get(rutaCursos(estudianteId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(cursoId))
                .andExpect(jsonPath("$[0].codigo").isString())
                .andExpect(jsonPath("$[0].nombre").value("Software Avanzado"))
                .andExpect(jsonPath("$[0].capacidad").value(3));
    }

    @Test
    void devuelveListaVaciaSiElEstudianteNoTieneCursos() throws Exception {
        mvc.perform(get(rutaCursos(registrarEstudiante())))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void consultarDevuelve404SiElEstudianteNoExiste() throws Exception {
        String ruta = rutaCursos(Long.MAX_VALUE);
        problema(mvc.perform(get(ruta)), 404, ruta);
    }

    @Test
    void devuelveProblemDetailsParaIdentificadoresInvalidosYJsonIncorrecto() throws Exception {
        for (String id : new String[] { "0", "-1", "abc", "9223372036854775808" }) {
            String ruta = "/api/students/" + id + "/courses";
            problema(mvc.perform(get(ruta)), 400, ruta)
                    .andExpect(jsonPath("$.errores[0].campo").value("id"));
        }
        problema(asignar(-1, 1), 400, rutaCursos(-1));
        long estudianteId = registrarEstudiante();
        String ruta = rutaCursos(estudianteId);
        problema(asignar(estudianteId, 0), 400, ruta)
                .andExpect(jsonPath("$.errores[0].campo").value("cursoId"));
        problema(enviar(ruta, "{\"cursoId\":1.5}"), 400, ruta)
                .andExpect(jsonPath("$.title").value("JSON inválido"));
        problema(enviar(ruta, "{\"cursoId\":\"1\"}"), 400, ruta)
                .andExpect(jsonPath("$.title").value("JSON inválido"));
        problema(enviar("/api/students", "{"), 400, "/api/students")
                .andExpect(jsonPath("$.title").value("JSON inválido"));
    }

    @Test
    void ocultaElMensajeDeUnErrorInterno() throws Exception {

        var handler = mock(ConsultarCursosHandler.class);
        when(handler.handle(new ConsultarCursosQuery(1L)))
                .thenThrow(new IllegalStateException("Detalle interno de persistencia"));
        var mvcConFallo = MockMvcBuilders.standaloneSetup(new ConsultarCursosEndpoint(handler))
                .setControllerAdvice(new ManejadorGlobalExcepciones())
                .build();
        String ruta = rutaCursos(1);

        problema(mvcConFallo.perform(get(ruta)), 500, ruta)
                .andExpect(jsonPath("$.detail").value("Ocurrió un error inesperado al procesar la solicitud."));
    }

    private int intentarAsignacion(long estudianteId, long cursoId, CountDownLatch preparadas,
            CountDownLatch salida) throws Exception {

        preparadas.countDown();
        assertThat(salida.await(10, TimeUnit.SECONDS)).isTrue();
        return asignar(estudianteId, cursoId).andReturn().getResponse().getStatus();
    }

    private ResultActions problema(ResultActions respuesta, int estado, String ruta) throws Exception {

        respuesta.andExpect(status().is(estado))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").isString())
                .andExpect(jsonPath("$.status").value(estado))
                .andExpect(jsonPath("$.detail").isString())
                .andExpect(jsonPath("$.instance").isString());
        return respuesta.andExpect(jsonPath("$.instance").value(ruta));
    }

    private ResultActions asignar(long estudianteId, long cursoId) throws Exception {
        return enviar(rutaCursos(estudianteId), """
                {"cursoId":%d}
                """.formatted(cursoId));
    }

    private ResultActions enviar(String ruta, String cuerpo) throws Exception {
        return mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private long registrarEstudiante() throws Exception {
        return idDe(enviar("/api/students", estudiante(clave())));
    }

    private long registrarCurso(int capacidad) throws Exception {
        return idDe(enviar("/api/courses", curso(clave(), capacidad)));
    }

    private long idDe(ResultActions respuesta) throws Exception {
        var resultado = respuesta.andExpect(status().isCreated()).andReturn();
        return json.readTree(resultado.getResponse().getContentAsByteArray()).get("id").asLong();
    }

    private String estudiante(String carne) {
        return """
                {"carne":"%s","nombre":"Juan Pérez","correo":"juan@example.com"}
                """.formatted(carne);
    }

    private String curso(String codigo, int capacidad) {
        return """
                {"codigo":"%s","nombre":"Software Avanzado","capacidad":%d}
                """.formatted(codigo, capacidad);
    }

    private String clave() {
        return UUID.randomUUID().toString().substring(0, 20);
    }

    private String rutaCursos(long id) {
        return "/api/students/" + id + "/courses";
    }
}
