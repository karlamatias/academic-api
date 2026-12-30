package com.academic_api.curso.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

//Representacion persistente del modulo curso 
@Entity
@Table(name = "courses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PACKAGE)
public class CursoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "code", nullable = false, length = 30)
    private String codigo;

    @Column(name = "name", nullable = false, length = 150)
    private String nombre;

    @Column(name = "capacity", nullable = false)
    private int capacidad;

    @Column(name = "available_places", nullable = false)
    private int lugaresDisponibles;

    public void descontarLugar() {
        if (lugaresDisponibles <= 0) {
            throw new IllegalStateException("El curso no tiene lugares disponibles.");
        }
        lugaresDisponibles--;
    }
}
