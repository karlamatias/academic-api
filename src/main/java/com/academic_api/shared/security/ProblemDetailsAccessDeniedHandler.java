package com.academic_api.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.json.JsonMapper;

public class ProblemDetailsAccessDeniedHandler implements AccessDeniedHandler {
    private final JsonMapper json = JsonMapper.builder().build();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException exception) throws IOException {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "El usuario autenticado no posee el permiso requerido.");
        problema.setType(URI.create("about:blank"));
        problema.setTitle("Acceso denegado");
        problema.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(403);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(json.writeValueAsString(problema));
    }
}
