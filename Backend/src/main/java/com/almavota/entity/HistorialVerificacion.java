package com.almavota.entity;

import com.almavota.enums.EstadoVerificacion;
import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Data
@Table(name = "historial_verificacion")
public class HistorialVerificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "historial_verificacion_sequence")
    @SequenceGenerator(
            name = "historial_verificacion_sequence",
            sequenceName = "historial_verificacion_sequence",
            allocationSize = 1
    )
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ciudadano", nullable = false)
    private Ciudadano ciudadano;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", nullable = false, length = 20)
    private EstadoVerificacion estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 20)
    private EstadoVerificacion estadoNuevo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_administrador", nullable = false)
    private Administrador administrador;

    @Column(name = "fecha_resolucion", nullable = false)
    private Instant fechaResolucion = Instant.now();

    @Column(length = 500)
    private String motivo;
}
