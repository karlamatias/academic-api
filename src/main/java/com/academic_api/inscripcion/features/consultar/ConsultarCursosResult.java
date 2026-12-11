package com.academic_api.inscripcion.features.consultar;

//Salida interna de consultar producida por el Handler. 
public record ConsultarCursosResult(Long id, String codigo, String nombre, int capacidad) {
}