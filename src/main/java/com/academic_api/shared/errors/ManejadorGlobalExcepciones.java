package com.academic_api.shared.errors;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.security.authentication.BadCredentialsException;

//Adaptador transversal de errores HTTP. 
@Slf4j
@RestControllerAdvice
public class ManejadorGlobalExcepciones {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail camposInvalidos(MethodArgumentNotValidException error, HttpServletRequest solicitud) {
        var problema = crear(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "Corrija los campos indicados.", solicitud);

        problema.setProperty("errores", error.getBindingResult().getFieldErrors().stream()
                .map(this::errorDeCampo)
                .toList());
        return problema;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail parametrosInvalidos(HandlerMethodValidationException error, HttpServletRequest solicitud) {
        // Un valor de salida invalido se debe a la aplicacion y se trata como fallo
        // interno.
        if (error.isForReturnValue()) {
            return inesperado(error, solicitud);
        }

        var campos = new ArrayList<Map<String, String>>();
        if (!error.getValueResults().isEmpty()) {
            campos.add(errorDeIdentificador());
        }

        error.getBeanResults().stream()
                .flatMap(resultado -> resultado.getFieldErrors().stream())
                .map(this::errorDeCampo)
                .forEach(campos::add);
        var problema = crear(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "Corrija los campos indicados.", solicitud);
        problema.setProperty("errores", campos);
        return problema;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail tipoInvalido(HttpServletRequest solicitud) {
        return identificadorInvalido(solicitud);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail jsonInvalido(HttpServletRequest solicitud) {
        return crear(HttpStatus.BAD_REQUEST, "JSON inválido",
                "Envíe un cuerpo JSON válido con los tipos de datos esperados.", solicitud);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ProblemDetail recursoNoEncontrado(RecursoNoEncontradoException error, HttpServletRequest solicitud) {
        return crear(HttpStatus.NOT_FOUND, "Recurso no encontrado", error.getMessage(), solicitud);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ProblemDetail conflicto(ReglaNegocioException error, HttpServletRequest solicitud) {
        return crear(HttpStatus.CONFLICT, "Conflicto", error.getMessage(), solicitud);
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credencialesInvalidas(BadCredentialsException error, HttpServletRequest solicitud) {
        return crear(HttpStatus.UNAUTHORIZED, "No autenticado",
                "Las credenciales no son válidas.", solicitud);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail argumentoInvalido(IllegalArgumentException error, HttpServletRequest solicitud) {
        return crear(HttpStatus.BAD_REQUEST, "Datos inválidos", error.getMessage(), solicitud);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception error, HttpServletRequest solicitud) {

        if (error instanceof ErrorResponse respuesta && respuesta.getStatusCode().is4xxClientError()) {
            int estado = respuesta.getStatusCode().value();
            String titulo = switch (estado) {
                case 404 -> "Recurso no encontrado";
                case 405 -> "Método no permitido";
                case 406 -> "Formato de respuesta no aceptable";
                case 415 -> "Tipo de contenido no admitido";
                default -> "Solicitud inválida";
            };
            return crear(HttpStatus.valueOf(estado), titulo, "No se pudo procesar la solicitud.", solicitud);
        }

        log.error("Error interno al procesar una solicitud", error);
        return crear(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ocurrió un error inesperado al procesar la solicitud.", solicitud);
    }


    private ProblemDetail identificadorInvalido(HttpServletRequest solicitud) {
        var problema = crear(HttpStatus.BAD_REQUEST, "Identificador inválido",
                "El identificador debe ser un entero positivo.", solicitud);
        problema.setProperty("errores", List.of(errorDeIdentificador()));
        return problema;
    }


    private Map<String, String> errorDeCampo(FieldError campo) {
        return Map.of("campo", campo.getField(), "mensaje", campo.getDefaultMessage());
    }


    private Map<String, String> errorDeIdentificador() {
        return Map.of("campo", "id", "mensaje", "El identificador debe ser un entero positivo.");
    }

    private ProblemDetail crear(HttpStatus estado, String titulo, String detalle, HttpServletRequest solicitud) {
        
        var problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setType(URI.create("about:blank"));
        problema.setTitle(titulo);
        problema.setInstance(URI.create(solicitud.getRequestURI()));
        return problema;
    }
}
