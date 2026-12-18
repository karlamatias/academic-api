package com.academic_api.inscripcion.features.consultarporcurso;

import com.academic_api.inscripcion.infrastructure.persistence.InscripcionRepository;
import com.academic_api.curso.infrastructure.persistence.CursoRepository;
import com.academic_api.shared.errors.RecursoNoEncontradoException;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de consulta por curso. Convierte el rango local del usuario a instantes
// explícitos para que la consulta sea independiente de la zona del servidor.
@Service
@RequiredArgsConstructor
public class ConsultarEstudiantesPorCursoHandler {

    private static final ZoneId ZONA_ACADEMICA = ZoneId.of("America/Guatemala");
    private final CursoRepository cursos;
    private final InscripcionRepository inscripciones;

    @Transactional(readOnly = true)
    public List<ConsultarEstudianteResult> handle(ConsultarEstudiantesPorCursoQuery consulta) {
        if (!cursos.existsByCodigo(consulta.codigo())) {
            throw new RecursoNoEncontradoException("El curso no existe.");
        }
        var desde = consulta.desde().atStartOfDay(ZONA_ACADEMICA).toInstant();
        var hasta = consulta.hasta().plusDays(1).atStartOfDay(ZONA_ACADEMICA).toInstant();
        return inscripciones.buscarEstudiantesPorCursoYFecha(consulta.codigo(), desde, hasta).stream()
                .map(estudiante -> new ConsultarEstudianteResult(estudiante.getId(), estudiante.getCarne(),
                        estudiante.getNombre(), estudiante.getCorreo(), estudiante.getFechaAsignacion()))
                .toList();
    }
}
