package com.almavota.dto;

import com.almavota.enums.TipoEstado;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PropuestaResponseDTO {

    private Long id_propuesta;
    private String titulo;
    private String descripcion;
    private LocalDate fechaCreacion;
    private TipoEstado estado;
}