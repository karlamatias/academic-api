package com.academic_api.shared.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "auth.jwt")
public record JwtProperties(String secret, String issuer, long accessTokenTtl) {
    public Duration duracion() {
        return Duration.ofSeconds(accessTokenTtl);
    }
}
