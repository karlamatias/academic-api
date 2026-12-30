package com.academic_api.inscripcion.features.consultarporcurso;

import java.time.Instant;

// Salida interna de la consulta de estudiantes por curso.
public record ConsultarEstudianteResult(Long id, String carne, String nombre, String correo,
        Instant fechaAsignacion) {
}
