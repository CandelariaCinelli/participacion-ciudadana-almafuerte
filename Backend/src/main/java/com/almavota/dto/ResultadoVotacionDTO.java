package com.almavota.dto;

import com.almavota.enums.TipoVoto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResultadoVotacionDTO {
    private TipoVoto voto;
    private Long cantidadVotos;
    private Double porcentaje;

}
