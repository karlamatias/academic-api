package com.academic_api.inscripcion.features.asignar;

//Entrada de escritura que el Endpoint de asignar arma para el Handler. 
public record AsignarCursoCommand(Long estudianteId, Long cursoId) {
}