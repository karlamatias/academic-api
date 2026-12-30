package com.academic_api.curso.features.registrar;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

//Adaptador HTTP de la feature curso.registrar. Es un  controller
@RestController
@RequiredArgsConstructor
public class RegistrarCursoEndpoint {
        /**
         * Handler inyectado por constructor que ejecuta el caso de uso y aplica sus
         * reglas.
         */
        private final RegistrarCursoHandler handler;

        @PostMapping("/api/courses")
        @ResponseStatus(HttpStatus.CREATED)
        public RegistrarCursoResponse registrar(

                        @Valid @RequestBody RegistrarCursoRequest solicitud) {

                var resultado = handler
                                .handle(new RegistrarCursoCommand(solicitud.codigo(), solicitud.nombre(),
                                                solicitud.capacidad()));

                return new RegistrarCursoResponse(resultado.id(), resultado.codigo(), resultado.nombre(),
                                resultado.capacidad(), resultado.lugaresDisponibles());
        }
}
