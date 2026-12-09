package com.almavota.repository;

import com.almavota.entity.HistorialVerificacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialVerificacionRepository extends JpaRepository<HistorialVerificacion, Long> {
    List<HistorialVerificacion> findAllByCiudadano_IdUsuarioOrderByFechaResolucionDesc(Long idCiudadano);

    long countByEstadoNuevo(com.almavota.enums.EstadoVerificacion estadoNuevo);
}
