package com.academic_api.curso.features.registrar;

//Salida interna de registrar producida por el Handler. Contiene los datos de el curso guardado para que el Endpoint construya el cuerpo HTTP.
public record RegistrarCursoResult(Long id, String codigo, String nombre, int capacidad, int lugaresDisponibles) {

    public RegistrarCursoResult(Long id, String codigo, String nombre, int capacidad) {
        this(id, codigo, nombre, capacidad, capacidad);
    }
}
