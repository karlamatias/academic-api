package com.academic_api.estudiante.features.registrar;

import com.academic_api.estudiante.domain.Estudiante;
import com.academic_api.estudiante.infrastructure.persistence.EstudianteMapper;
import com.academic_api.estudiante.infrastructure.persistence.EstudianteRepository;
import com.academic_api.shared.errors.ReglaNegocioException;
import com.academic_api.shared.errors.RestriccionUnica;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de registrar del modulo estudiante. 
@Service
@RequiredArgsConstructor
public class RegistrarEstudianteHandler {

    private static final String DUPLICADO = "Ya existe un estudiante con ese carné.";
    private final EstudianteRepository repositorio;

    @Transactional
    public RegistrarEstudianteResult handle(RegistrarEstudianteCommand comando) {
        // La consulta previa permite detectar el caso frecuente de duplicidad antes de
        // intentar insertar.
        if (repositorio.existsByCarne(comando.carne())) {
            throw new ReglaNegocioException(DUPLICADO);
        }

        // Se construye el record con ID nulo porque la base genera la clave primaria al
        // guardar.
        var dominio = new Estudiante(null, comando.carne(), comando.nombre(), comando.correo());
        try {

            // El mapper crea la entidad y el repositorio sincroniza la escritura con la
            // base.
            var guardado = EstudianteMapper.aDominio(
                    repositorio.saveAndFlush(EstudianteMapper.aEntidad(dominio)));
            return new RegistrarEstudianteResult(guardado.id(), guardado.carne(), guardado.nombre(), guardado.correo());
            
        } catch (DataIntegrityViolationException error) {

            if (RestriccionUnica.coincide(error, "uq_students_carne")) {
                throw new ReglaNegocioException(DUPLICADO);
            }
            throw error;
        }
    }
}