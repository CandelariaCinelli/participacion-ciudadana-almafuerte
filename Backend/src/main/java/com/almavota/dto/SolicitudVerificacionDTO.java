package com.almavota.dto;

import com.almavota.enums.EstadoVerificacion;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class SolicitudVerificacionDTO {
    private Long idUsuario;
    private String nombre;
    private String email;
    private String dni;
    private EstadoVerificacion estado;
    private Instant fechaRegistro;
    private Instant fechaResolucion;
    private String motivoRechazo;
    private String resueltoPor;
    private long participacionesRegistradas;
}
