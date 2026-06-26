package com.almavota.entity;

import com.almavota.enums.TipoVoto;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "tbl_voto")
public class Voto {
    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "voto_sequence"
    )
    @SequenceGenerator(
            name = "voto_sequence",
            sequenceName = "voto_sequence",
            allocationSize = 1
    )
    private Long id_voto;
    @Enumerated(EnumType.STRING)
    private TipoVoto voto;
    private LocalDateTime fechaHoraVoto;

    //relacion con el usuario
    @ManyToOne
    @JoinColumn(name = "id_usuario", nullable = true)
    private Usuario ciudadano;

    //relacion con propuesta
    @ManyToOne
    @JoinColumn(name = "id_propuesta", nullable = true)
    private Propuesta propuesta;

    @ManyToOne
    @JoinColumn(name = "id_debate", nullable = true)
    private Debate debate;
}