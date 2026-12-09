package com.almavota.dto;

import com.almavota.enums.TipoContenido;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Date;

@Data
@AllArgsConstructor
public class ComentarioResponseDTO {
    private Long idComentario;
    private String contenido;
    private String nombreAutor;
    private Date fecha;
    private TipoContenido tipoContenido;
    private Long idContenido;
}
