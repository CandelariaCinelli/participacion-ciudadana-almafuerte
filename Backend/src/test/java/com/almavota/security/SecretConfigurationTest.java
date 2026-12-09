package com.almavota.security;

import com.almavota.repository.UsuarioRepository;
import com.almavota.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SecretConfigurationTest {
    private final ApplicationContextRunner jwtContext = new ApplicationContextRunner()
            .withBean(JwtService.class, JwtService::new);

    @Test
    void noArrancaJwtSiFaltaElSecretoDeFirma() {
        jwtContext.run(context -> assertThat(context).hasFailed());
    }

    @Test
    void arrancaJwtConSecretoConfigurado() {
        jwtContext.withPropertyValues("almavota.jwt.secret=" + "a".repeat(32))
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void noCreaCuentasPrivilegiadasSiNoSeConfiguranCredenciales() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        ApplicationContextRunner initializerContext = new ApplicationContextRunner()
                .withUserConfiguration(DataInitializer.class)
                .withBean(UsuarioRepository.class, () -> usuarios)
                .withBean(PasswordEncoder.class, () -> passwordEncoder);

        initializerContext.run(context -> {
            assertThat(context).hasNotFailed();
            CommandLineRunner runner = context.getBean(CommandLineRunner.class);
            try {
                runner.run();
            } catch (Exception exception) {
                throw new AssertionError("El inicializador sin credenciales debe finalizar sin crear cuentas.", exception);
            }
        });

        verifyNoInteractions(usuarios, passwordEncoder);
    }
}
