package com.almavota.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Data
@Table(
        name = "historial_debate",
        indexes = @Index(name = "idx_historial_debate_debate_fecha", columnList = "id_debate, fecha_hora")
)
public class HistorialDebate {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "historial_debate_sequence")
    @SequenceGenerator(
            name = "historial_debate_sequence",
            sequenceName = "historial_debate_sequence",
            allocationSize = 1
    )
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_debate", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Debate debate;

    @Column(name = "fecha_hora", nullable = false)
    private Instant fechaHora = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_responsable", nullable = false)
    private Usuario responsable;

    @Column(nullable = false, length = 30)
    private String accion;

    @Column(name = "cambios_json", nullable = false, length = 4000)
    private String cambiosJson;
}
