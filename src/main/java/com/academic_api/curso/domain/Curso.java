package com.academic_api.curso.domain;

// Modelo de dominio del modulo curso.
public record Curso(Long id, String codigo, String nombre, int capacidad, int lugaresDisponibles) {

    public Curso {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad debe ser mayor que cero.");
        }
        if (lugaresDisponibles < 0 || lugaresDisponibles > capacidad) {
            throw new IllegalArgumentException("Los lugares disponibles deben estar entre cero y la capacidad.");
        }
    }

    // Compatibilidad interna para los casos que representan un curso nuevo completo.
    public Curso(Long id, String codigo, String nombre, int capacidad) {
        this(id, codigo, nombre, capacidad, capacidad);
    }
}
