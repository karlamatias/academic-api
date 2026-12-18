package com.academic_api.inscripcion.infrastructure.persistence;

import java.time.Instant;

// Proyección de lectura para evitar cargar entidades adicionales durante la consulta.
public interface EstudianteAsignadoProjection {
    Long getId();
    String getCarne();
    String getNombre();
    String getCorreo();
    Instant getFechaAsignacion();
}
