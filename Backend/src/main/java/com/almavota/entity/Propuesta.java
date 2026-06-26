package com.almavota.entity;

import com.almavota.enums.TipoEstado;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "tbl_propuesta")
public class Propuesta {
    @Id
    @SequenceGenerator(
            name = "propuesta_sequence",
            sequenceName = "propuesta_sequence",
            allocationSize = 1
    )
    @GeneratedValue(
            generator = "propuesta_sequence",
            strategy = GenerationType.SEQUENCE
    )
    private Long idPropuesta;
    private String titulo;

    @Column(length = 500)
    private String descripcion;

    private LocalDate fechaCreacion;

    @Enumerated(EnumType.STRING)
    private TipoEstado estado;
}
