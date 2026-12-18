package com.academic_api.curso.features.registrar;

//Representacion de salida 
public record RegistrarCursoResponse(Long id, String codigo, String nombre, int capacidad, int lugaresDisponibles) {
}
