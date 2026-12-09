package com.almavota.security;

import com.almavota.entity.Administrador;
import com.almavota.entity.Auditor;
import com.almavota.enums.TipoRol;
import com.almavota.repository.UsuarioRepository;
import com.almavota.validation.PoliticaPassword;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Value("${almavota.admin.email:}")
    private String emailAdministrador;

    @Value("${almavota.admin.password:}")
    private String passwordAdministrador;

    @Value("${almavota.auditor.email:}")
    private String emailAuditor;

    @Value("${almavota.auditor.password:}")
    private String passwordAuditor;

    @Bean
    CommandLineRunner init(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            crearAdministrador(usuarioRepository, passwordEncoder);
            crearAuditor(usuarioRepository, passwordEncoder);
        };
    }

    private void crearAdministrador(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        if (emailAdministrador.isBlank() || passwordAdministrador.isBlank()) {
            logger.warn("No se creó una cuenta inicial de administrador");
            return;
        }
        validarPasswordInicial(passwordAdministrador, "administrador");
        if (usuarioRepository.findByEmail(emailAdministrador).isPresent()) return;

        Administrador administrador = new Administrador();
        administrador.setNombre("Administrador");
        administrador.setEmail(emailAdministrador);
        administrador.setPassword(passwordEncoder.encode(passwordAdministrador));
        administrador.setRol(TipoRol.ADMINISTRADOR);
        usuarioRepository.save(administrador);
    }

    private void crearAuditor(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        if (emailAuditor.isBlank() || passwordAuditor.isBlank()) {
            logger.warn("No se creó una cuenta inicial de auditor");
            return;
        }
        validarPasswordInicial(passwordAuditor, "auditor");
        if (usuarioRepository.findByEmail(emailAuditor).isPresent()) return;

        Auditor auditor = new Auditor();
        auditor.setNombre("Auditor");
        auditor.setEmail(emailAuditor);
        auditor.setPassword(passwordEncoder.encode(passwordAuditor));
        auditor.setRol(TipoRol.AUDITOR);
        usuarioRepository.save(auditor);
    }

    private void validarPasswordInicial(String password, String tipoCuenta) {
        if (!PoliticaPassword.cumple(password)) {
            throw new IllegalStateException(
                    "La contraseña inicial de " + tipoCuenta + " no cumple la política: " + PoliticaPassword.MENSAJE
            );
        }
    }
}
