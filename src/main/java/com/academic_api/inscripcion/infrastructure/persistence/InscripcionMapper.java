package com.academic_api.inscripcion.infrastructure.persistence;

import com.academic_api.inscripcion.domain.Inscripcion;

// Mapper del modulo inscripcion. 
public final class InscripcionMapper {

    private InscripcionMapper() {
    }

    public static Inscripcion aDominio(InscripcionJpaEntity entidad) {

        return new Inscripcion(entidad.getId(), entidad.getEstudianteId(), entidad.getCursoId(),
                entidad.getFechaAsignacion());
    }

    public static InscripcionJpaEntity aEntidad(Inscripcion dominio) {

        return new InscripcionJpaEntity(dominio.id(), dominio.estudianteId(), dominio.cursoId(),
                dominio.fechaAsignacion());
    }
}
