package com.academic_api.curso.features.registrar;

import com.academic_api.curso.domain.Curso;
import com.academic_api.curso.infrastructure.persistence.CursoMapper;
import com.academic_api.curso.infrastructure.persistence.CursoRepository;
import com.academic_api.shared.errors.ReglaNegocioException;
import com.academic_api.shared.errors.RestriccionUnica;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

//Caso de uso de registrar del modulo curso. 
@Service
@RequiredArgsConstructor
public class RegistrarCursoHandler {

    private static final String DUPLICADO = "Ya existe un curso con ese código.";
    private final CursoRepository repositorio;

    @Transactional
    public RegistrarCursoResult handle(RegistrarCursoCommand comando) {

        if (repositorio.existsByCodigo(comando.codigo())) {
            throw new ReglaNegocioException(DUPLICADO);
        }

        var dominio = new Curso(null, comando.codigo(), comando.nombre(), comando.capacidad());
        try {

            // El mapper crea la entidad y el repositorio sincroniza la escritura con la
            // base.
            var guardado = CursoMapper.aDominio(
                    repositorio.saveAndFlush(CursoMapper.aEntidad(dominio)));
            return new RegistrarCursoResult(guardado.id(), guardado.codigo(), guardado.nombre(), guardado.capacidad(),
                    guardado.lugaresDisponibles());

        } catch (DataIntegrityViolationException error) {

            if (RestriccionUnica.coincide(error, "uq_courses_code")) {
                throw new ReglaNegocioException(DUPLICADO);
            }
            throw error;
        }
    }
}
