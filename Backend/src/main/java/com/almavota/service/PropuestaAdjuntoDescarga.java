package com.almavota.service;

import org.springframework.core.io.Resource;

public record PropuestaAdjuntoDescarga(
        Resource recurso,
        String nombreArchivo,
        String tipoMime,
        long tamanoBytes
) {
}
