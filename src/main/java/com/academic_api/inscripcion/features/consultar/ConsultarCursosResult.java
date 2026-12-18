package com.academic_api.inscripcion.features.consultar;

//Salida interna de consultar producida por el Handler. 
public record ConsultarCursosResult(Long id, String codigo, String nombre, int capacidad, int lugaresDisponibles) {

    public ConsultarCursosResult(Long id, String codigo, String nombre, int capacidad) {
        this(id, codigo, nombre, capacidad, capacidad);
    }
}
