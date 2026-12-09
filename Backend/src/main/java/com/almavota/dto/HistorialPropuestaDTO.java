package com.almavota.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class HistorialPropuestaDTO {
    private Instant fechaHora;
    private String responsable;
    private String accion;
    private String cambiosJson;
}
