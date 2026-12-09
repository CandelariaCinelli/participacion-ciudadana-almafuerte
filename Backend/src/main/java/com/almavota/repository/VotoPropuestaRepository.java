package com.almavota.repository;

import com.almavota.entity.VotoPropuesta;
import com.almavota.enums.TipoVoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VotoPropuestaRepository extends JpaRepository<VotoPropuesta, Long> {
    long countByPropuesta_IdPropuestaAndVoto(Long idPropuesta, TipoVoto voto);

    boolean existsByPropuesta_IdPropuesta(Long idPropuesta);
}
