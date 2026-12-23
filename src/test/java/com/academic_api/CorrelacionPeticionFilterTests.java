package com.academic_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.academic_api.shared.observability.CorrelacionPeticionFilter;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelacionPeticionFilterTests {
    private final CorrelacionPeticionFilter filtro = new CorrelacionPeticionFilter();

    @AfterEach
    void limpiaMdc() {
        MDC.clear();
    }

    @Test
    void conservaIdentificadorValidoYLimpiaMdc() throws Exception {
        var solicitud = new MockHttpServletRequest("GET", "/api/students/1/courses");
        solicitud.addHeader("X-Correlation-Id", "prueba-e5-001");
        var respuesta = new MockHttpServletResponse();
        var observado = new AtomicReference<String>();

        filtro.doFilter(solicitud, respuesta, (req, res) -> observado.set(MDC.get("correlationId")));

        assertThat(respuesta.getHeader("X-Correlation-Id")).isEqualTo("prueba-e5-001");
        assertThat(observado).hasValue("prueba-e5-001");
        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void reemplazaIdentificadorInvalidoPorUuid() throws Exception {
        var solicitud = new MockHttpServletRequest("GET", "/actuator/health");
        solicitud.addHeader("X-Correlation-Id", "invalido\nforjado");
        var respuesta = new MockHttpServletResponse();

        filtro.doFilter(solicitud, respuesta, (req, res) -> { });

        assertThat(respuesta.getHeader("X-Correlation-Id")).matches("[0-9a-f-]{36}");
        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void limpiaMdcAunqueLaCadenaFalle() {
        var solicitud = new MockHttpServletRequest("GET", "/api/fallo");
        var respuesta = new MockHttpServletResponse();

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                filtro.doFilter(solicitud, respuesta, (req, res) -> { throw new IllegalStateException("fallo"); }))
                .isInstanceOf(IllegalStateException.class);
        assertThat(MDC.get("correlationId")).isNull();
    }
}
