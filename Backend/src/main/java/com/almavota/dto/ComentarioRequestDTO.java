package com.almavota.dto;

import com.almavota.enums.TipoContenido;
import lombok.Data;

@Data
public class ComentarioRequestDTO {
    private String contenido;
    private TipoContenido tipoContenido;
    private Long idContenido;
}
