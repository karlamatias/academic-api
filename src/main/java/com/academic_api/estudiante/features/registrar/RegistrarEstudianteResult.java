package com.academic_api.estudiante.features.registrar;

//Salida interna de registrar producida por el Handler.
//  Contiene los datos de el estudiante guardado para que el Endpoint construya el cuerpo HTTP.
public record RegistrarEstudianteResult(Long id, String carne, String nombre, String correo) {
}