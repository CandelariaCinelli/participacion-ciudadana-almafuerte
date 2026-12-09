package com.almavota.entity;

import com.almavota.enums.TipoVoto;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(
        name = "voto_propuesta",
        indexes = @Index(name = "idx_voto_propuesta_propuesta", columnList = "id_propuesta")
)
public class VotoPropuesta {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "voto_propuesta_sequence")
    @SequenceGenerator(name = "voto_propuesta_sequence", sequenceName = "voto_propuesta_sequence", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_propuesta", nullable = false)
    private Propuesta propuesta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVoto voto;
}
