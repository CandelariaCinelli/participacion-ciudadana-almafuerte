package com.almavota.postgres;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Guarda de aislamiento de la suite PostgreSQL.
 *
 * <p>Se ejecuta como BeanFactoryPostProcessor, es decir, antes de crear DataSource, Flyway o cualquier
 * otro bean. Comprueba la configuración efectiva del entorno (después de DynamicPropertySource y de
 * cualquier variable externa) y falla si no corresponde exclusivamente al contenedor de pruebas.
 */
public final class AislamientoPostgres {

    private static volatile Esperado esperado;

    private AislamientoPostgres() {
    }

    /** Valores que la configuración efectiva debe tener para poder arrancar la suite. */
    public record Esperado(
            String jdbcUrl,
            String usuario,
            String password,
            Path directorioTemporal,
            String urlPush
    ) {
        public Esperado {
            Objects.requireNonNull(jdbcUrl, "jdbcUrl");
            Objects.requireNonNull(usuario, "usuario");
            Objects.requireNonNull(password, "password");
            Objects.requireNonNull(directorioTemporal, "directorioTemporal");
            Objects.requireNonNull(urlPush, "urlPush");
        }
    }

    public static void activar(Esperado nuevo) {
        esperado = Objects.requireNonNull(nuevo, "nuevo");
    }

    static Esperado activo() {
        Esperado actual = esperado;
        if (actual == null) {
            throw new IllegalStateException(
                    "La suite PostgreSQL no registró el contenedor de pruebas antes de iniciar Spring.");
        }
        return actual;
    }

    /**
     * Verifica la configuración efectiva. No imprime valores sensibles: solo indica la clave incorrecta.
     */
    public static void verificar(Environment env, Esperado e) {
        exigirIgual(env, "spring.datasource.url", e.jdbcUrl());
        exigirIgual(env, "spring.datasource.username", e.usuario());
        exigirIgual(env, "spring.datasource.password", e.password());
        exigirIgualSiDefinida(env, "spring.datasource.driver-class-name", "org.postgresql.Driver");

        exigirIgualSiDefinida(env, "spring.flyway.url", e.jdbcUrl());
        exigirIgualSiDefinida(env, "spring.flyway.user", e.usuario());
        exigirIgualSiDefinida(env, "spring.flyway.password", e.password());
        exigirIgual(env, "spring.flyway.enabled", "true");
        exigirIgual(env, "spring.flyway.locations", "classpath:db/migration");
        exigirIgual(env, "spring.flyway.clean-disabled", "true");
        exigirNoEs(env, "spring.flyway.clean-on-validation-error", "true");

        exigirIgual(env, "spring.jpa.hibernate.ddl-auto", "validate");

        exigirIgual(env, "almavota.uploads.directorio", e.directorioTemporal().resolve("uploads").toString());
        exigirIgual(env, "almavota.adjuntos.directorio", e.directorioTemporal().resolve("adjuntos").toString());

        exigirIgual(env, "almavota.push.expo.url", e.urlPush());
        String host = URI.create(e.urlPush()).getHost();
        if (!"127.0.0.1".equals(host) && !"localhost".equals(host)) {
            throw new IllegalStateException("La URL de notificaciones de pruebas debe ser local.");
        }
    }

    private static void exigirIgual(Environment env, String clave, String esperado) {
        if (!Objects.equals(env.getProperty(clave), esperado)) {
            throw new IllegalStateException(
                    "Configuración efectiva no permitida para la suite PostgreSQL: " + clave);
        }
    }

    private static void exigirIgualSiDefinida(Environment env, String clave, String esperado) {
        String real = env.getProperty(clave);
        if (real != null && !real.equals(esperado)) {
            throw new IllegalStateException(
                    "Configuración efectiva no permitida para la suite PostgreSQL: " + clave);
        }
    }

    private static void exigirNoEs(Environment env, String clave, String valorProhibido) {
        if (valorProhibido.equals(env.getProperty(clave))) {
            throw new IllegalStateException(
                    "Configuración efectiva no permitida para la suite PostgreSQL: " + clave);
        }
    }

    /** Solo se activa con @Import en la suite PostgreSQL; no es escaneable por la suite H2. */
    public static class Configuracion {

        @Bean
        static BeanFactoryPostProcessor guardaAislamientoPostgres() {
            return beanFactory -> verificar(beanFactory.getBean(Environment.class), activo());
        }
    }
}
