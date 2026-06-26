package com.almavota.dto;

import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoVoto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResultadoAuditorDTO {
    private Long idVoto;
    private Long idContenido;
    private TipoContenido tipoContenido;
    private TipoVoto tipoVoto;
    private LocalDateTime fechaVoto;

}
