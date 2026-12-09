package com.almavota.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Data
@Table(
        name = "historial_propuesta",
        indexes = @Index(name = "idx_historial_propuesta_propuesta_fecha", columnList = "id_propuesta, fecha_hora")
)
public class HistorialPropuesta {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "historial_propuesta_sequence")
    @SequenceGenerator(
            name = "historial_propuesta_sequence",
            sequenceName = "historial_propuesta_sequence",
            allocationSize = 1
    )
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_propuesta", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Propuesta propuesta;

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
