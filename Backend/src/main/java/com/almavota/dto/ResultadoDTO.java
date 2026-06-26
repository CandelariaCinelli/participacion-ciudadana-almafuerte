package com.almavota.dto;

import com.almavota.enums.TipoContenido;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResultadoDTO {
    private Long idContenido;
    private TipoContenido tipoContenido;
    private String titulo;
    private Long totalVotos;
    private List<ResultadoVotacionDTO> resultados;

}
