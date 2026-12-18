package com.academic_api.inscripcion.features.asignar;

import java.time.Instant;

//Representaciion de salida
public record AsignarCursoResponse(Long id, Long estudianteId, Long cursoId, Instant fechaAsignacion) {
}
