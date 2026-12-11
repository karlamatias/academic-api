package com.academic_api.estudiante.features.registrar;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Adaptador HTTP de la feature estudiante.registrar. Es como un controller
@RestController
@RequiredArgsConstructor
public class RegistrarEstudianteEndpoint {

    private final RegistrarEstudianteHandler handler;

    @PostMapping("/api/students")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistrarEstudianteResponse registrar(
            @Valid @RequestBody RegistrarEstudianteRequest solicitud) {

        // El Command lleva al Handler los datos ya extraidos, sin introducir
        // dependencias de HTTP.
        var resultado = handler
                .handle(new RegistrarEstudianteCommand(solicitud.carne(), solicitud.nombre(), solicitud.correo()));

        // Se construye el cuerpo de respuesta con los valores devueltos por el caso de
        // uso.
        return new RegistrarEstudianteResponse(resultado.id(), resultado.carne(), resultado.nombre(),
                resultado.correo());
    }
}