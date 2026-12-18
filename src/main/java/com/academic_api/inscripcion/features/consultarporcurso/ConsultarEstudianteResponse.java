package com.academic_api.inscripcion.features.consultarporcurso;

import java.time.Instant;

// Representación HTTP de un estudiante asignado.
public record ConsultarEstudianteResponse(Long id, String carne, String nombre, String correo,
        Instant fechaAsignacion) {
}
