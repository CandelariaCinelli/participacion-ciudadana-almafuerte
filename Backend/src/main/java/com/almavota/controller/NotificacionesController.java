package com.almavota.controller;

import com.almavota.dto.RegistroDispositivoPushDTO;
import com.almavota.service.NotificacionesPushService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notificaciones")
public class NotificacionesController {
    private final NotificacionesPushService notificacionesPushService;

    public NotificacionesController(NotificacionesPushService notificacionesPushService) {
        this.notificacionesPushService = notificacionesPushService;
    }

    @PostMapping("/dispositivos")
    public ResponseEntity<Void> registrarDispositivo(@RequestBody RegistroDispositivoPushDTO solicitud) {
        notificacionesPushService.registrarDispositivo(solicitud.token());
        return ResponseEntity.noContent().build();
    }
}
