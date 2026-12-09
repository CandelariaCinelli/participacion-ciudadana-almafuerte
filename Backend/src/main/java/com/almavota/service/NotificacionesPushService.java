package com.almavota.service;

import com.almavota.entity.DispositivoPush;
import com.almavota.repository.DispositivoPushRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class NotificacionesPushService {
    private static final Logger logger = LoggerFactory.getLogger(NotificacionesPushService.class);
    private static final int MAXIMO_DESTINATARIOS_POR_ENVIO = 100;
    private final DispositivoPushRepository dispositivoPushRepository;
    private final RestClient clienteExpo;

    public NotificacionesPushService(
            DispositivoPushRepository dispositivoPushRepository,
            RestClient.Builder restClientBuilder,
            @Value("${almavota.push.expo.url:https://exp.host}") String urlExpo
    ) {
        this.dispositivoPushRepository = dispositivoPushRepository;
        this.clienteExpo = restClientBuilder
                .baseUrl(urlExpo)
                .build();
    }

    /** Registra un token de Expo sin duplicarlo. El endpoint público no exige sesión: ver informe de etapa. */
    public void registrarDispositivo(String token) {
        if (token == null || !token.matches("(Expo|Exponent)PushToken\\[[^\\]]+\\]")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El token de Expo no es válido.");
        }
        dispositivoPushRepository.findByToken(token)
                .orElseGet(() -> dispositivoPushRepository.save(new DispositivoPush(token)));
    }

    public void enviarNuevaConsulta(Long idPropuesta, String titulo) {
        List<String> tokens = dispositivoPushRepository.findAll().stream()
                .map(dispositivo -> dispositivo.getToken())
                .toList();

        for (int inicio = 0; inicio < tokens.size(); inicio += MAXIMO_DESTINATARIOS_POR_ENVIO) {
            List<Map<String, Object>> mensajes = tokens.subList(
                            inicio,
                            Math.min(inicio + MAXIMO_DESTINATARIOS_POR_ENVIO, tokens.size())
                    ).stream()
                    .map(token -> Map.<String, Object>of(
                            "to", token,
                            "title", "Nueva consulta ciudadana",
                            "body", titulo,
                            "sound", "default",
                            "priority", "high",
                            "channelId", "consultas",
                            "data", Map.of("idPropuesta", idPropuesta, "tipo", "nueva-consulta")
                    ))
                    .toList();

            try {
                clienteExpo.post()
                        .uri("/--/api/v2/push/send")
                        .body(mensajes)
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientException excepcion) {
                logger.error(
                        "Expo no aceptó el envío de notificaciones para la propuesta {}.",
                        idPropuesta,
                        excepcion
                );
            }
        }
    }
}
