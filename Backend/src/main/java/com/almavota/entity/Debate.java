package com.almavota.entity;

import com.almavota.enums.TipoEstado;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.Instant;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;


@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "tbl_debate")
public class Debate {
    @Id
    @SequenceGenerator(
            name = "debate_sequence",
            sequenceName = "debate_sequence",
            allocationSize = 1
    )
    @GeneratedValue(
            generator = "debate_sequence",
            strategy = GenerationType.SEQUENCE
    )

    private Long idDebate;
    private String titulo;
    @Column(length = 500)
    private String descripcion;
    private Date fechaCreacion;

    @Enumerated(EnumType.STRING)
    private TipoEstado estado = TipoEstado.EN_PROGRESO;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "debate_imagenes", joinColumns = @JoinColumn(name = "id_debate"))
    @Column(name = "url_imagen", nullable = false, length = 500)
    private List<String> imagenes = new ArrayList<>();

    // La auditoría la completa el servidor: se ignora en el cuerpo de las peticiones.
    @JsonIgnore
    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_creado_por")
    private Usuario creadoPor;

    @JsonIgnore
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_actualizado_por")
    private Usuario actualizadoPor;

    @PrePersist
    private void establecerValoresIniciales() {
        if (estado == null) estado = TipoEstado.EN_PROGRESO;
        if (fechaCreacion == null) fechaCreacion = new Date();
        Instant ahora = Instant.now();
        if (creadoEn == null) creadoEn = ahora;
        if (actualizadoEn == null) actualizadoEn = creadoEn;
    }

    @PostLoad
    private void completarEstadoAnterior() {
        if (estado == null) estado = TipoEstado.EN_PROGRESO;
    }
}