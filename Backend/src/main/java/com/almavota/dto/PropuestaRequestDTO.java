package com.almavota.dto;

import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class PropuestaRequestDTO {

    private String titulo;
    private String descripcion;
    private LocalDate fechaCreacion;
    private TipoEstado estado;
    private TipoCategoria categoria;
    private List<String> imagenes;
}
