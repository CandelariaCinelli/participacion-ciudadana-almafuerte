package com.almavota.dto;

import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoEstado;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

/** Participación del ciudadano autenticado. Nunca incluye la opción elegida. */
@Data
@AllArgsConstructor
public class ParticipacionDTO {
    private TipoContenido tipoContenido;
    private Long idContenido;
    private String titulo;
    private TipoCategoria categoria;
    private Instant fechaParticipacion;
    private TipoEstado estado;
}
