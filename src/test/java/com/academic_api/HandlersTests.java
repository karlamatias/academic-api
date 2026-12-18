package com.academic_api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.academic_api.curso.domain.Curso;
import com.academic_api.curso.features.registrar.*;
import com.academic_api.curso.infrastructure.persistence.*;
import com.academic_api.estudiante.domain.Estudiante;
import com.academic_api.estudiante.features.registrar.*;
import com.academic_api.estudiante.infrastructure.persistence.*;
import com.academic_api.inscripcion.domain.Inscripcion;
import com.academic_api.inscripcion.features.asignar.*;
import com.academic_api.inscripcion.features.consultar.*;
import com.academic_api.inscripcion.infrastructure.persistence.*;
import com.academic_api.shared.errors.ReglaNegocioException;
import com.academic_api.shared.errors.RecursoNoEncontradoException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

// Pruebas unitarias de los casos de uso. 
class HandlersTests {

        private final EstudianteRepository estudiantes = mock(EstudianteRepository.class);
        private final CursoRepository cursos = mock(CursoRepository.class);
        private final InscripcionRepository inscripciones = mock(InscripcionRepository.class);

        @Test
        void registrarEstudianteDevuelveLosDatosPersistidos() {
                var guardado = new Estudiante(1L, "E1", "Ana", "ana@example.com");
                when(estudiantes.saveAndFlush(any())).thenReturn(EstudianteMapper.aEntidad(guardado));

                var resultado = new RegistrarEstudianteHandler(estudiantes)
                                .handle(new RegistrarEstudianteCommand("E1", "Ana", "ana@example.com"));

                assertThat(resultado).isEqualTo(new RegistrarEstudianteResult(1L, "E1", "Ana", "ana@example.com"));
        }

        @Test
        void registrarCursoDevuelveLosDatosPersistidos() {
                when(cursos.saveAndFlush(any())).thenReturn(CursoMapper.aEntidad(new Curso(3L, "C1", "Bases", 2)));

                var resultado = new RegistrarCursoHandler(cursos).handle(new RegistrarCursoCommand("C1", "Bases", 2));

                assertThat(resultado).isEqualTo(new RegistrarCursoResult(3L, "C1", "Bases", 2));
        }

        @Test
        void registrarEstudianteTraduceLaRestriccionUnicaTrasLaComprobacionPrevia() {
                var error = new DataIntegrityViolationException("Error al guardar",
                                new SQLException(
                                                "Índice duplicado \"PUBLIC.UQ_STUDENTS_CARNE_INDEX_B ON PUBLIC.STUDENTS\"",
                                                "23505"));
                when(estudiantes.saveAndFlush(any())).thenThrow(error);

                assertThatThrownBy(() -> new RegistrarEstudianteHandler(estudiantes)
                                .handle(new RegistrarEstudianteCommand("E1", "Ana", "ana@example.com")))
                                .isInstanceOf(ReglaNegocioException.class)
                                .hasMessage("Ya existe un estudiante con ese carné.");
        }

        @Test
        void registrarCursoPropagaUnaViolacionDeIntegridadDistintaDelCodigoDuplicado() {
                var error = new DataIntegrityViolationException("Error al guardar",
                                new SQLException("Restricción \"CK_COURSES_CAPACITY\"", "23513"));
                when(cursos.saveAndFlush(any())).thenThrow(error);

                assertThatThrownBy(() -> new RegistrarCursoHandler(cursos)
                                .handle(new RegistrarCursoCommand("C1", "Bases", 2)))
                                .isSameAs(error);
        }

        @Test
        void asignarBloqueaElCursoAntesDeContarCuposYGuardar() {
                when(estudiantes.existsById(1L)).thenReturn(true);
                when(cursos.buscarParaAsignacion(3L)).thenReturn(
                                Optional.of(CursoMapper.aEntidad(new Curso(3L, "C1", "Bases", 2, 1))));
                when(inscripciones.saveAndFlush(any())).thenReturn(
                                InscripcionMapper.aEntidad(new Inscripcion(4L, 1L, 3L)));

                var resultado = new AsignarCursoHandler(inscripciones, estudiantes, cursos)
                                .handle(new AsignarCursoCommand(1L, 3L));

                assertThat(resultado).isEqualTo(new AsignarCursoResult(4L, 1L, 3L));
                // inOrder comprueba la secuencia de llamadas a los colaboradores simulados.
                var orden = inOrder(cursos, inscripciones);
                orden.verify(cursos).buscarParaAsignacion(3L);
                orden.verify(inscripciones).existsByEstudianteIdAndCursoId(1L, 3L);
                orden.verify(inscripciones).saveAndFlush(any());
        }

        @Test
        void asignarRechazaUnCursoLlenoSinGuardar() {
                when(estudiantes.existsById(1L)).thenReturn(true);
                when(cursos.buscarParaAsignacion(3L)).thenReturn(
                                Optional.of(CursoMapper.aEntidad(new Curso(3L, "C1", "Bases", 1, 0))));

                assertThatThrownBy(() -> new AsignarCursoHandler(inscripciones, estudiantes, cursos)
                                .handle(new AsignarCursoCommand(1L, 3L)))
                                .isInstanceOf(ReglaNegocioException.class);

                verify(inscripciones, never()).saveAndFlush(any());
        }

        @Test
        void consultarConvierteLosCursosEncontradosEnResultados() {
                when(estudiantes.existsById(1L)).thenReturn(true);
                when(inscripciones.buscarCursos(1L)).thenReturn(
                                List.of(CursoMapper.aEntidad(new Curso(3L, "C1", "Bases", 2))));

                var resultado = new ConsultarCursosHandler(estudiantes, inscripciones)
                                .handle(new ConsultarCursosQuery(1L));

                assertThat(resultado).containsExactly(new ConsultarCursosResult(3L, "C1", "Bases", 2));
        }

        @Test
        void consultarRechazaEstudiantesInexistentesAntesDeBuscarCursos() {
                assertThatThrownBy(() -> new ConsultarCursosHandler(estudiantes, inscripciones)
                                .handle(new ConsultarCursosQuery(1L)))
                                .isInstanceOf(RecursoNoEncontradoException.class);
                // Cuando falta el estudiante, la ejecucion debe detenerse antes de consultar
                // las inscripciones.
                verifyNoInteractions(inscripciones);
        }

        @Test
        void cursoRechazaLugaresFueraDeSuCapacidad() {
                assertThatThrownBy(() -> new Curso(3L, "C1", "Bases", 2, 3))
                                .isInstanceOf(IllegalArgumentException.class);
        }
}
