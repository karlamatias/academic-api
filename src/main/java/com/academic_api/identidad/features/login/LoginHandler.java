package com.academic_api.identidad.features.login;

import com.academic_api.identidad.infrastructure.persistence.UsuarioMapper;
import com.academic_api.identidad.infrastructure.persistence.UsuarioRepository;
import com.academic_api.shared.security.JwtProperties;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginHandler {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public LoginResult handle(LoginCommand comando) {
        var usuario = usuarios.findByUsuario(comando.usuario())
                .map(UsuarioMapper::aDominio)
                .filter(identidad -> identidad.habilitado()
                        && passwordEncoder.matches(comando.contrasena(), identidad.hashContrasena()))
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas."));

        var ahora = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .subject(usuario.usuario())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(jwtProperties.duracion()))
                .claim("roles", java.util.List.of(usuario.rol().name()))
                .claim("permissions", usuario.rol().permisos())
                .build();

        var encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        var token = jwtEncoder.encode(JwtEncoderParameters.from(encabezado, claims)).getTokenValue();
        return new LoginResult(token, "Bearer", jwtProperties.accessTokenTtl());
    }
}
