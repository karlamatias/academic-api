package com.academic_api.shared.observability;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelacionPeticionFilter extends OncePerRequestFilter {
    private static final Logger LOG = LoggerFactory.getLogger(CorrelacionPeticionFilter.class);
    private static final String HEADER = "X-Correlation-Id";
    private static final String CAMPO = "correlationId";
    private static final Pattern IDENTIFICADOR_VALIDO = Pattern.compile("[A-Za-z0-9._-]{1,100}");

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta,
            FilterChain cadena) throws ServletException, IOException {
        String correlacion = solicitud.getHeader(HEADER);
        if (correlacion == null || !IDENTIFICADOR_VALIDO.matcher(correlacion).matches()) {
            correlacion = UUID.randomUUID().toString();
        }
        MDC.put(CAMPO, correlacion);
        respuesta.setHeader(HEADER, correlacion);
        long inicio = System.nanoTime();
        try {
            cadena.doFilter(solicitud, respuesta);
        } finally {
            long duracionMs = (System.nanoTime() - inicio) / 1_000_000;
            LOG.info("Petición HTTP finalizada método={} ruta={} estado={} duraciónMs={}",
                    solicitud.getMethod(), solicitud.getRequestURI(), respuesta.getStatus(), duracionMs);
            MDC.remove(CAMPO);
        }
    }
}
