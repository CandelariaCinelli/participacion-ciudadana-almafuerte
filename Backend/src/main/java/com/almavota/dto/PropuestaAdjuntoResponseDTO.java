package com.almavota.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PropuestaAdjuntoResponseDTO {
    private Long idAdjunto;
    private String nombreArchivo;
    private String tipoMime;
    private long tamanoBytes;
    private String urlDescarga;
}
