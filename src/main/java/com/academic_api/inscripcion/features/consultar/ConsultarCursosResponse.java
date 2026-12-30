package com.academic_api.inscripcion.features.consultar;

//Representacioon de salida
public record ConsultarCursosResponse(Long id, String codigo, String nombre, int capacidad, int lugaresDisponibles) {
}
