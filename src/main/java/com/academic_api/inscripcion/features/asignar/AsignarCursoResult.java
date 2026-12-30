package com.academic_api.inscripcion.features.asignar;

import java.time.Instant;

/// Salida interna de asignar producida por el Handler.
public record AsignarCursoResult(Long id, Long estudianteId, Long cursoId, Instant fechaAsignacion) {

    public AsignarCursoResult(Long id, Long estudianteId, Long cursoId) {
        this(id, estudianteId, cursoId, Instant.EPOCH);
    }
}
