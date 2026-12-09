package com.almavota.dto;

import com.almavota.enums.EstadoVerificacion;
import lombok.Data;

@Data
public class ResolucionVerificacionRequestDTO {
    private EstadoVerificacion estado;
    private String motivo;
}
