package com.academic_api.estudiante.domain;

//Modelo de dominio del modulo estudiante. 
// El record representa los datos del registro academico y se ubica en domain para poder circular entre el Handler y el mapper como un valor Java.
public record Estudiante(Long id, String carne, String nombre, String correo) {
}
