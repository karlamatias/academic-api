package com.academic_api.identidad.domain;

import java.util.Set;

/** Roles demostrativos y los permisos que agrupan. La autorización final usa permisos. */
public enum Rol {
    ADMINISTRADOR(Set.of("courses:read", "courses:write")),
    CONSULTA(Set.of("courses:read"));

    private final Set<String> permisos;

    Rol(Set<String> permisos) {
        this.permisos = permisos;
    }

    public Set<String> permisos() {
        return permisos;
    }
}
