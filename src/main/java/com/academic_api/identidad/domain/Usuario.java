package com.academic_api.identidad.domain;

public record Usuario(Long id, String usuario, String hashContrasena, Rol rol, boolean habilitado) {
}
