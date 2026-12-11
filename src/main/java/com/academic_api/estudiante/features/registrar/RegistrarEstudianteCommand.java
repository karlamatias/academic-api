package com.academic_api.estudiante.features.registrar;

//Entrada de escritura que el Endpoint de registrar 
public record RegistrarEstudianteCommand(String carne, String nombre, String correo) {
}