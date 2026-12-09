package com.almavota.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Datos que un administrador puede enviar para crear o editar cuentas administrativas y ciudadanas.
 * Solo expone campos editables: no permite asignar rol, estado de verificación ni identificadores.
 * Los campos adicionales que envía el frontend se ignoran explícitamente.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@AllArgsConstructor
@NoArgsConstructor
public class DatosCuentaDTO {
    private String nombre;
    private String email;
    private String password;
}
