package com.academic_api.inscripcion.features.consultarporcurso;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Adaptador HTTP de la consulta por curso y rango de fechas.
@RestController
@RequiredArgsConstructor
public class ConsultarEstudiantesPorCursoEndpoint {

    private final ConsultarEstudiantesPorCursoHandler handler;

    @GetMapping("/api/courses/{code}/students")
    public List<ConsultarEstudianteResponse> consultar(
            @PathVariable("code") @NotBlank String codigo,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial debe ser menor o igual que la fecha final.");
        }
        return handler.handle(new ConsultarEstudiantesPorCursoQuery(codigo, desde, hasta)).stream()
                .map(estudiante -> new ConsultarEstudianteResponse(estudiante.id(), estudiante.carne(),
                        estudiante.nombre(), estudiante.correo(), estudiante.fechaAsignacion()))
                .toList();
    }
}
