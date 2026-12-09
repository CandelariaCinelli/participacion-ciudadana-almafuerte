package com.almavota.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

/**
 * Clase de configuración global para declarar Beans necesarios
 * en los servicios de la aplicación (como el cliente HTTP para notificaciones push).
 */
@Configuration
public class AppConfig {

    /**
     * Define el Bean de RestClient.Builder para permitir peticiones HTTP,
     * necesario para la integración con Expo Notifications en NotificacionesPushService.
     */
    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    /** Reloj del sistema inyectable para que las reglas temporales sean verificables en pruebas. */
    @Bean
    public Clock reloj() {
        return Clock.systemUTC();
    }
}