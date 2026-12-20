package com.academic_api.identidad.infrastructure;

import com.academic_api.identidad.domain.Rol;
import com.academic_api.identidad.infrastructure.persistence.UsuarioJpaEntity;
import com.academic_api.identidad.infrastructure.persistence.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@EnableConfigurationProperties(BootstrapUsuarios.Properties.class)
public class BootstrapUsuarios {
    @Bean
    @ConditionalOnProperty(prefix = "auth.bootstrap", name = "enabled", havingValue = "true")
    ApplicationRunner crearUsuarios(Properties propiedades, UsuarioRepository usuarios, PasswordEncoder encoder) {
        return argumentos -> {
            crearSiNoExiste(usuarios, encoder, propiedades.adminUsername(), propiedades.adminPassword(), Rol.ADMINISTRADOR);
            crearSiNoExiste(usuarios, encoder, propiedades.readerUsername(), propiedades.readerPassword(), Rol.CONSULTA);
        };
    }

    private void crearSiNoExiste(UsuarioRepository usuarios, PasswordEncoder encoder,
            String nombre, String contrasena, Rol rol) {
        if (nombre == null || nombre.isBlank() || contrasena == null || contrasena.isBlank()) {
            throw new IllegalStateException("El bootstrap requiere usuario y contraseña configurados.");
        }
        if (usuarios.findByUsuario(nombre).isEmpty()) {
            usuarios.save(new UsuarioJpaEntity(nombre, encoder.encode(contrasena), rol, true));
        }
    }

    @ConfigurationProperties(prefix = "auth.bootstrap")
    public record Properties(boolean enabled, String adminUsername, String adminPassword,
            String readerUsername, String readerPassword) {
    }
}
