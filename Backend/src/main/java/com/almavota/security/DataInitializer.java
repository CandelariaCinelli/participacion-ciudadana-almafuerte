package com.almavota.security;

import com.almavota.entity.Administrador;
import com.almavota.entity.Auditor;
import com.almavota.enums.TipoRol;
import com.almavota.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner init(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            if(usuarioRepository.findByEmail(
                    "admin@almavota.com").isEmpty()) {

                Administrador admin =
                        new Administrador();

                admin.setNombre("Administrador");
                admin.setEmail("admin@almavota.com");
                admin.setPassword(
                        passwordEncoder.encode("admin123")
                );
                admin.setRol(
                        TipoRol.ADMINISTRADOR
                );

                usuarioRepository.save(admin);
            }

            if(usuarioRepository.findByEmail(
                    "auditor@almavota.com").isEmpty()) {

                Auditor auditor =
                        new Auditor();

                auditor.setNombre("Auditor");
                auditor.setEmail("auditor@almavota.com");
                auditor.setPassword(
                        passwordEncoder.encode("auditor123")
                );
                auditor.setRol(
                        TipoRol.AUDITOR
                );

                usuarioRepository.save(auditor);
            }

        };
    }
}