package com.academic_api.inscripcion.features.asignar;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.PathVariable;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

//Adaptador HTTP de la feature inscripcion.asignar. controller
@RestController
@RequiredArgsConstructor
public class AsignarCursoEndpoint {

    private final AsignarCursoHandler handler;

    @PostMapping("/api/students/{id}/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public AsignarCursoResponse asignar(
            @PathVariable("id") @Positive(message = "El identificador debe ser mayor que cero.") long id,
            @Valid @RequestBody AsignarCursoRequest solicitud) {

        var resultado = handler.handle(new AsignarCursoCommand(id, solicitud.cursoId()));
        return new AsignarCursoResponse(resultado.id(), resultado.estudianteId(), resultado.cursoId(),
                resultado.fechaAsignacion());
    }
}
