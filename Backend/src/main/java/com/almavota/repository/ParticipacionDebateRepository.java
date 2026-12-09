package com.almavota.repository;

import com.almavota.entity.ParticipacionDebate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipacionDebateRepository extends JpaRepository<ParticipacionDebate, Long> {
    boolean existsByCiudadano_IdUsuarioAndDebate_IdDebate(Long idCiudadano, Long idDebate);

    List<ParticipacionDebate> findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(Long idCiudadano);

    long countByDebate_IdDebate(Long idDebate);

    long countByCiudadano_IdUsuario(Long idCiudadano);
}
