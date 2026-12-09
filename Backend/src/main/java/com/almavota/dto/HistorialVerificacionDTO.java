package com.almavota.dto;

import com.almavota.enums.EstadoVerificacion;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class HistorialVerificacionDTO {
    private EstadoVerificacion estadoAnterior;
    private EstadoVerificacion estadoNuevo;
    private String administrador;
    private Instant fechaResolucion;
    private String motivo;
}
