package com.almavota.repository;

import com.almavota.entity.Participacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipacionRepository extends JpaRepository<Participacion, Long> {
    boolean existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(Long idCiudadano, Long idPropuesta);

    List<Participacion> findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(Long idCiudadano);

    long countByPropuesta_IdPropuesta(Long idPropuesta);

    long countByCiudadano_IdUsuario(Long idCiudadano);
}
