package com.almavota.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Data
@Table(
        name = "participacion",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_participacion_ciudadano_propuesta",
                columnNames = {"id_ciudadano", "id_propuesta"}
        ),
        indexes = @Index(name = "idx_participacion_propuesta", columnList = "id_propuesta")
)
public class Participacion {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "participacion_sequence")
    @SequenceGenerator(name = "participacion_sequence", sequenceName = "participacion_sequence", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ciudadano", nullable = false)
    private Ciudadano ciudadano;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_propuesta", nullable = false)
    private Propuesta propuesta;

    @Column(name = "fecha_participacion", nullable = false)
    private Instant fechaParticipacion = Instant.now();
}
