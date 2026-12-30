package com.academic_api.identidad.infrastructure.persistence;

import com.academic_api.identidad.domain.Usuario;

public final class UsuarioMapper {
    private UsuarioMapper() {
    }

    public static Usuario aDominio(UsuarioJpaEntity entidad) {
        return new Usuario(entidad.getId(), entidad.getUsuario(), entidad.getHashContrasena(),
                entidad.getRol(), entidad.isHabilitado());
    }

    public static UsuarioJpaEntity aEntidad(Usuario usuario) {
        return new UsuarioJpaEntity(usuario.usuario(), usuario.hashContrasena(), usuario.rol(), usuario.habilitado());
    }
}
