package com.academic_api.estudiante.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

// Contrato de persistencia del modulo estudiante.
public interface EstudianteRepository extends JpaRepository<EstudianteJpaEntity, Long> {
    boolean existsByCarne(String carne);
}
