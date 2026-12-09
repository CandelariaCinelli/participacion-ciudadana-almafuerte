package com.almavota.dto;

import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PropuestaResponseDTO {

    private Long id_propuesta;
    private String titulo;
    private String descripcion;
    private LocalDate fechaCreacion;
    private TipoEstado estado;
    private TipoCategoria categoria;
    private List<String> imagenes;
    private List<PropuestaAdjuntoResponseDTO> adjuntos;
    private Instant creadoEn;
    private String creadoPor;
    private Instant actualizadoEn;
    private String actualizadoPor;
    private boolean tieneVotos;
}