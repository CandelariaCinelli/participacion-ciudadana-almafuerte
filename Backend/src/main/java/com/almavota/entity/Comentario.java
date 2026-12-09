package com.almavota.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.almavota.enums.TipoContenido;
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
@Table(name = "tbl_comentario")
public class Comentario {
    @Id
    @SequenceGenerator(
            name = "contenido_sequence",
            sequenceName = "contenido_sequence",
            allocationSize = 1
    )
    @GeneratedValue(
            generator = "contenido_sequence",
            strategy = GenerationType.SEQUENCE
    )
    private Long id_comentario;
    private String contenido;
    private Date fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contenido")
    private TipoContenido tipoContenido;

    @Column(name = "id_contenido")
    private Long idContenido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ciudadano")
    @JsonIgnore
    private Ciudadano ciudadano;
}