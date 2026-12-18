package com.academic_api.inscripcion.features.asignar;

import com.academic_api.inscripcion.domain.Inscripcion;
import com.academic_api.inscripcion.infrastructure.persistence.InscripcionMapper;
import com.academic_api.inscripcion.infrastructure.persistence.InscripcionRepository;
import com.academic_api.curso.infrastructure.persistence.CursoRepository;
import com.academic_api.estudiante.infrastructure.persistence.EstudianteRepository;
import com.academic_api.shared.errors.RecursoNoEncontradoException;
import com.academic_api.shared.errors.ReglaNegocioException;
import com.academic_api.shared.errors.RestriccionUnica;
import lombok.RequiredArgsConstructor;
import java.time.Instant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

//Caso de uso de asignar del modulo inscripcion. 
@Service
@RequiredArgsConstructor
public class AsignarCursoHandler {

    private static final String DUPLICADO = "El estudiante ya está inscrito en ese curso.";
    private final InscripcionRepository repositorio;
    private final EstudianteRepository estudiantes;
    private final CursoRepository cursos;

    @Transactional
    public AsignarCursoResult handle(AsignarCursoCommand comando) {

        if (!estudiantes.existsById(comando.estudianteId())) {
            throw new RecursoNoEncontradoException("El estudiante no existe.");
        }

        var curso = cursos.buscarParaAsignacion(comando.cursoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("El curso no existe."));

        if (repositorio.existsByEstudianteIdAndCursoId(comando.estudianteId(), comando.cursoId())) {
            throw new ReglaNegocioException(DUPLICADO);
        }

        if (curso.getLugaresDisponibles() <= 0) {
            throw new ReglaNegocioException("El curso no tiene cupos disponibles.");
        }

        // El curso está bloqueado pesimistamente durante toda la transacción. El
        // decremento y la inscripción se confirman o revierten juntos.
        curso.descontarLugar();
        var dominio = new Inscripcion(null, comando.estudianteId(), comando.cursoId(), Instant.now());
        try {

            var guardado = InscripcionMapper.aDominio(
                    repositorio.saveAndFlush(InscripcionMapper.aEntidad(dominio)));
            return new AsignarCursoResult(guardado.id(), guardado.estudianteId(), guardado.cursoId(),
                    guardado.fechaAsignacion());

        } catch (DataIntegrityViolationException error) {

            if (RestriccionUnica.coincide(error, "uq_inscripciones_student_course")) {
                throw new ReglaNegocioException(DUPLICADO);
            }
            throw error;
        }
    }
}
