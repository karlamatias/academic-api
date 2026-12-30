package com.academic_api.inscripcion.domain;

import java.time.Instant;

//Modelo de dominio del modulo inscripcion.
public record Inscripcion(Long id, Long estudianteId, Long cursoId, Instant fechaAsignacion) {

    public Inscripcion(Long id, Long estudianteId, Long cursoId) {
        this(id, estudianteId, cursoId, Instant.EPOCH);
    }
}
