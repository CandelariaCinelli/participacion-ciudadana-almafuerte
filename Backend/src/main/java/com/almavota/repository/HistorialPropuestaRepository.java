package com.almavota.repository;

import com.almavota.entity.HistorialPropuesta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialPropuestaRepository extends JpaRepository<HistorialPropuesta, Long> {
    List<HistorialPropuesta> findAllByPropuesta_IdPropuestaOrderByFechaHoraDesc(Long idPropuesta);
}
