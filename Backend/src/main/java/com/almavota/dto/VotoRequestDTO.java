package com.almavota.dto;

import com.almavota.enums.TipoVoto;

import lombok.Data;


@Data

public class VotoRequestDTO {
    private TipoVoto voto;
    private Long idPropuesta;
    private Long idDebate;
}
