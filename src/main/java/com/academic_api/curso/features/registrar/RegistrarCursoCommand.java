package com.academic_api.curso.features.registrar;

//Entrada de escritura que el Endpoint de registrar arma para el Handler.
public record RegistrarCursoCommand(String codigo, String nombre, int capacidad) {
}