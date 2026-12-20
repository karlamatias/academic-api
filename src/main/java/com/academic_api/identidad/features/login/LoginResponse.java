package com.academic_api.identidad.features.login;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {
}
