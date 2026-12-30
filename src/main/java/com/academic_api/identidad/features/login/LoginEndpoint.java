package com.academic_api.identidad.features.login;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LoginEndpoint {
    private final LoginHandler handler;

    @PostMapping("/api/auth/login")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.OK)
    public LoginResponse login(@Valid @RequestBody LoginRequest solicitud) {
        var resultado = handler.handle(new LoginCommand(solicitud.usuario(), solicitud.contrasena()));
        return new LoginResponse(resultado.accessToken(), resultado.tokenType(), resultado.expiresIn());
    }
}
