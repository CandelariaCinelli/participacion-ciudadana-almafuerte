package com.almavota.dto;

import com.almavota.enums.EstadoVerificacion;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class EstadoCiudadanoDTO {
    private EstadoVerificacion estadoVerificacion;
    private Instant fechaRegistro;
    private Instant fechaResolucion;
    private String motivoRechazo;
}
