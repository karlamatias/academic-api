package com.academic_api.inscripcion.features.consultar;

import com.academic_api.curso.infrastructure.persistence.CursoMapper;
import com.academic_api.estudiante.infrastructure.persistence.EstudianteRepository;
import com.academic_api.inscripcion.infrastructure.persistence.InscripcionRepository;
import com.academic_api.shared.errors.RecursoNoEncontradoException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

//Caso de uso de consultar del modulo inscripcion
@Service
@RequiredArgsConstructor
public class ConsultarCursosHandler {

    private final EstudianteRepository estudiantes;
    private final InscripcionRepository inscripciones;

    @Transactional(readOnly = true)
    public List<ConsultarCursosResult> handle(ConsultarCursosQuery consulta) {

        if (!estudiantes.existsById(consulta.estudianteId())) {
            throw new RecursoNoEncontradoException("El estudiante no existe.");
        }

        return inscripciones.buscarCursos(consulta.estudianteId()).stream()
                .map(CursoMapper::aDominio)
                .map(curso -> new ConsultarCursosResult(
                        curso.id(), curso.codigo(), curso.nombre(), curso.capacidad(), curso.lugaresDisponibles()))
                .toList();
    }
}
