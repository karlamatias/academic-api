package com.academic_api.inscripcion.features.consultar;

import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

//Adaptador HTTP de la feature inscripcion.consultar. controller
@RestController
@RequiredArgsConstructor
public class ConsultarCursosEndpoint {

        private final ConsultarCursosHandler handler;

        @GetMapping("/api/students/{id}/courses")
        public List<ConsultarCursosResponse> consultar(
                        @PathVariable("id") @Positive(message = "El identificador debe ser mayor que cero.") long id) {

                // La Query concentra los datos de entrada. El flujo transforma cada Result enun elemento de la respuesta.
                return handler.handle(new ConsultarCursosQuery(id)).stream()
                                .map(curso -> new ConsultarCursosResponse(
                                                curso.id(), curso.codigo(), curso.nombre(), curso.capacidad(),
                                                curso.lugaresDisponibles()))
                                .toList();
        }
}
