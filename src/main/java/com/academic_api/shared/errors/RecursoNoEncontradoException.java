package com.academic_api.shared.errors;

/**
 * Excepcion compartida que indica que el caso de uso necesita un estudiante o un curso que no esta registrado. 
 * Los Handlers pueden lanzarla sin conocer HTTP. 
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        
        super(mensaje);
    }
}