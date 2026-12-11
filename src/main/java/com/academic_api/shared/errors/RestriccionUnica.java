package com.academic_api.shared.errors;

import java.sql.SQLException;
import java.util.regex.Pattern;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Utilidad compartida por las tres features de escritura para identificar una
 * violacion de unicidad.
 
 */
public final class RestriccionUnica {
  
    private RestriccionUnica() {
    }

    public static boolean coincide(DataIntegrityViolationException error, String restriccion) {
        // El patron admite un prefijo de esquema y el sufijo que H2 puede generar para
        // el indice.
        var nombre = Pattern.compile(
                "^(?:[A-Z0-9_]+\\.)?" + Pattern.quote(restriccion)
                        + "(?:_INDEX_[A-Z0-9]+)?(?:\\s|$)",
                Pattern.CASE_INSENSITIVE);

        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof ConstraintViolationException violacion
                    && "23505".equals(violacion.getSQLState())
                    && violacion.getConstraintName() != null
                    && nombre.matcher(violacion.getConstraintName()).find()) {
                return true;
            }
          
            if (causa instanceof SQLException sql && "23505".equals(sql.getSQLState())
                    && sql.getMessage() != null) {
            
                int inicio = sql.getMessage().indexOf('"');
                int fin = sql.getMessage().indexOf('"', inicio + 1);
                if (inicio >= 0 && fin > inicio
                        && nombre.matcher(sql.getMessage().substring(inicio + 1, fin)).find()) {
                    return true;
                }
            }
        }
        // Si ninguna causa coincide, el Handler debe conservar el diagnostico de
        // integridad original.
        return false;
    }
}