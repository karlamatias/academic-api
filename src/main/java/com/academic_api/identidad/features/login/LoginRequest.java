package com.academic_api.identidad.features.login;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String usuario, @NotBlank String contrasena) {
}
