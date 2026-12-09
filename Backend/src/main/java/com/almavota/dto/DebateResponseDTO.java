package com.almavota.dto;

import com.almavota.enums.TipoEstado;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DebateResponseDTO {
    private Long idDebate;
    private String titulo;
    private String descripcion;
    private Date fechaCreacion;
    private TipoEstado estado;
    private List<String> imagenes;
    private Instant creadoEn;
    private String creadoPor;
    private Instant actualizadoEn;
    private String actualizadoPor;
    private boolean tieneVotos;
}
