package com.academic_api.inscripcion.features.asignar;

/// Salida interna de asignar producida por el Handler.
public record AsignarCursoResult(Long id, Long estudianteId, Long cursoId) {
}