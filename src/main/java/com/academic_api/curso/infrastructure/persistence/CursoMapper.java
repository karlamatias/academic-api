package com.academic_api.curso.infrastructure.persistence;

import com.academic_api.curso.domain.Curso;

//Mapper del modulo curso. Reside junto a la entidad para traducir entre el core y JPA
public final class CursoMapper {

    private CursoMapper() {
    }

    public static Curso aDominio(CursoJpaEntity entidad) {
        return new Curso(entidad.getId(), entidad.getCodigo(), entidad.getNombre(), entidad.getCapacidad(),
                entidad.getLugaresDisponibles());
    }

    public static CursoJpaEntity aEntidad(Curso dominio) {
        return new CursoJpaEntity(dominio.id(), dominio.codigo(), dominio.nombre(), dominio.capacidad(),
                dominio.lugaresDisponibles());
    }
}
