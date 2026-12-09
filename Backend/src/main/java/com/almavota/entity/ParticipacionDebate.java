package com.almavota.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

/** Registra que un ciudadano participó en un debate, sin guardar la opción elegida. */
@Entity
@Data
@Table(
        name = "participacion_debate",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_participacion_ciudadano_debate",
                columnNames = {"id_ciudadano", "id_debate"}
        ),
        indexes = @Index(name = "idx_participacion_debate_debate", columnList = "id_debate")
)
public class ParticipacionDebate {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "participacion_debate_sequence")
    @SequenceGenerator(name = "participacion_debate_sequence", sequenceName = "participacion_debate_sequence", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ciudadano", nullable = false)
    private Ciudadano ciudadano;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_debate", nullable = false)
    private Debate debate;

    @Column(name = "fecha_participacion", nullable = false)
    private Instant fechaParticipacion = Instant.now();
}
