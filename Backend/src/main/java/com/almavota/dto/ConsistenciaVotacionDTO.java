package com.almavota.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConsistenciaVotacionDTO {
    private long participaciones;
    private long votosAnonimos;
    private boolean consistente;
}
