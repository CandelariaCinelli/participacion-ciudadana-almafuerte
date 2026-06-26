package com.almavota.dto;

import com.almavota.enums.TipoEstado;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;


@Data
@AllArgsConstructor
public class PropuestaRequestDTO {

    private String titulo;
    private String descripcion;
    private LocalDate fechaCreacion;
    private TipoEstado estado;
}
