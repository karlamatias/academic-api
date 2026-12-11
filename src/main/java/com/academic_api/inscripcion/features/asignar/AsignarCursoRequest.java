package com.academic_api.inscripcion.features.asignar;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

//Cuerpo JSON recibido por el Endpoint de asignar. 
public record AsignarCursoRequest(
        
        @NotNull(message = "El identificador del curso es obligatorio.")
        @Positive(message = "El identificador del curso debe ser mayor que cero.")
        Long cursoId
) {
}