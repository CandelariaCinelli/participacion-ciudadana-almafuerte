package com.almavota.dto;


import com.almavota.enums.TipoVoto;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;


@Data
@Builder
public class VotoResponseDTO {
    private Long idVoto;
    private String mensaje;
    private TipoVoto voto;
    private LocalDateTime fechaHoraVoto;
    private String comprobante;
}
