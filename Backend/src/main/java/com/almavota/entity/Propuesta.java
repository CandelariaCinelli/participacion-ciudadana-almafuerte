package com.almavota.entity;

import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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
    @Column(nullable = false, length = 255)
    private String titulo;

    @Column(length = 2000)
    private String descripcion;

    private LocalDate fechaCreacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoEstado estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoCategoria categoria;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "propuesta_imagenes", joinColumns = @JoinColumn(name = "id_propuesta"))
    @Column(name = "url_imagen", nullable = false, length = 500)
    private List<String> imagenes = new ArrayList<>();

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_creado_por")
    private Usuario creadoPor;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_actualizado_por")
    private Usuario actualizadoPor;

    @PrePersist
    private void establecerFechasIniciales() {
        Instant ahora = Instant.now();
        if (creadoEn == null) creadoEn = ahora;
        if (actualizadoEn == null) actualizadoEn = creadoEn;
    }
}
