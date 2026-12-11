package com.academic_api.estudiante.infrastructure.persistence;

import com.academic_api.estudiante.domain.Estudiante;

// Mapper explicito del mdulo estudiante.
//Reside junto a la entidad para traducir entre el core y la capa de persistencia JPA mediante metodos estáticos
public final class EstudianteMapper {

    private EstudianteMapper() {
    }

    public static Estudiante aDominio(EstudianteJpaEntity entidad) {
        return new Estudiante(entidad.getId(), entidad.getCarne(), entidad.getNombre(), entidad.getCorreo());
    }

    public static EstudianteJpaEntity aEntidad(Estudiante dominio) {
        return new EstudianteJpaEntity(dominio.id(), dominio.carne(), dominio.nombre(), dominio.correo());
    }
}
