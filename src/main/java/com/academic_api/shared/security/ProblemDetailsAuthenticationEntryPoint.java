package com.academic_api.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import tools.jackson.databind.json.JsonMapper;

public class ProblemDetailsAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final JsonMapper json = JsonMapper.builder().build();

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Se requiere autenticación para acceder a este recurso.");
        problema.setType(URI.create("about:blank"));
        problema.setTitle("No autenticado");
        problema.setInstance(URI.create(request.getRequestURI()));
        response.setStatus(401);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("WWW-Authenticate", "Bearer");
        response.getWriter().write(json.writeValueAsString(problema));
    }
}
