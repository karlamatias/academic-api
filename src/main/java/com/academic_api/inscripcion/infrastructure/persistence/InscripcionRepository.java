package com.academic_api.inscripcion.infrastructure.persistence;

import com.academic_api.curso.infrastructure.persistence.CursoJpaEntity;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

//Contrato de persistencia del modulo inscripcion.
public interface InscripcionRepository extends JpaRepository<InscripcionJpaEntity, Long> {

    boolean existsByEstudianteIdAndCursoId(Long estudianteId, Long cursoId);

    long countByCursoId(Long cursoId);

    @Query("""
            select curso from CursoJpaEntity curso, InscripcionJpaEntity inscripcion
            where inscripcion.cursoId = curso.id and inscripcion.estudianteId = :estudianteId
            order by curso.id
            """)
    List<CursoJpaEntity> buscarCursos(Long estudianteId);
}
