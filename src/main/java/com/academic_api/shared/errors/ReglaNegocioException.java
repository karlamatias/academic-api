package com.academic_api.shared.errors;

/**
 * Excepcion compartida que indica que una regla de negocio impide completar el caso de uso, 
 * como duplicidad o falta de cupos. 
 * Los Handlers pueden lanzarla sin conocer HTTP. 
 */
public class ReglaNegocioException extends RuntimeException {
  
    public ReglaNegocioException(String mensaje) {
        
        super(mensaje);
    }
}