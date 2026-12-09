package com.almavota.entity;

import com.almavota.enums.TipoVoto;
import jakarta.persistence.*;
import lombok.Data;

/** Opción elegida en un debate. No referencia al ciudadano ni a su participación. */
@Entity
@Data
@Table(
        name = "voto_debate",
        indexes = @Index(name = "idx_voto_debate_debate", columnList = "id_debate")
)
public class VotoDebate {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "voto_debate_sequence")
    @SequenceGenerator(name = "voto_debate_sequence", sequenceName = "voto_debate_sequence", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_debate", nullable = false)
    private Debate debate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVoto voto;
}
