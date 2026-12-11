package com.academic_api.curso.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

//Contrato de persistencia del modulo curso. 
public interface CursoRepository extends JpaRepository<CursoJpaEntity, Long> {

    boolean existsByCodigo(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select curso from CursoJpaEntity curso where curso.id = :id")
    Optional<CursoJpaEntity> buscarParaAsignacion(Long id);
}
