package com.almavota.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ResumenVerificacionesDTO {
    private long pendientes;
    private long verificados;
    private long rechazados;
}
