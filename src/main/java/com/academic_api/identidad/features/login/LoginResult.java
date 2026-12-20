package com.academic_api.identidad.features.login;

public record LoginResult(String accessToken, String tokenType, long expiresIn) {
}
