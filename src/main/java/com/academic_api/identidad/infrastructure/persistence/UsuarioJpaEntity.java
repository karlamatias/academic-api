package com.academic_api.identidad.infrastructure.persistence;

import com.academic_api.identidad.domain.Rol;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
public class UsuarioJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true)
    private String usuario;

    @Column(name = "password_hash", nullable = false)
    private String hashContrasena;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Rol rol;

    @Column(name = "enabled", nullable = false)
    private boolean habilitado;

    public UsuarioJpaEntity(String usuario, String hashContrasena, Rol rol, boolean habilitado) {
        this.usuario = usuario;
        this.hashContrasena = hashContrasena;
        this.rol = rol;
        this.habilitado = habilitado;
    }
}
