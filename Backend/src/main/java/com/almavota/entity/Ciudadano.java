package com.almavota.entity;

import jakarta.persistence.*;
import lombok.Data;
import com.almavota.enums.EstadoVerificacion;

import java.time.Instant;

@Entity
@Data
@Table(name = "ciudadano")
public class Ciudadano extends Usuario {
    @Column(unique = true, length = 20)
    private String dni;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_verificacion", nullable = false, length = 20)
    private EstadoVerificacion estadoVerificacion = EstadoVerificacion.PENDIENTE;

    @Column(name = "fecha_registro", nullable = false)
    private Instant fechaRegistro;

    @Column(name = "fecha_resolucion")
    private Instant fechaResolucion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_administrador_resolucion")
    private Administrador administradorResolucion;

    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;

    @PrePersist
    private void establecerValoresIniciales() {
        if (estadoVerificacion == null) {
            estadoVerificacion = EstadoVerificacion.PENDIENTE;
        }
        if (fechaRegistro == null) {
            fechaRegistro = Instant.now();
        }
    }
}
