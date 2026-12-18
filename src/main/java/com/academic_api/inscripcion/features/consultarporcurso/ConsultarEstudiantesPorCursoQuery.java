package com.academic_api.inscripcion.features.consultarporcurso;

import java.time.LocalDate;

// Entrada de la consulta de estudiantes de un curso y rango de fechas.
public record ConsultarEstudiantesPorCursoQuery(String codigo, LocalDate desde, LocalDate hasta) {
}
