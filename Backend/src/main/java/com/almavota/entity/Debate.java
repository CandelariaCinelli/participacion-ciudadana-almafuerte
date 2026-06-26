package com.almavota.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;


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
}