package com.almavota.repository;

import com.almavota.entity.PropuestaAdjunto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PropuestaAdjuntoRepository extends JpaRepository<PropuestaAdjunto, Long> {
    List<PropuestaAdjunto> findAllByPropuesta_IdPropuestaIn(List<Long> idsPropuesta);

    List<PropuestaAdjunto> findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(Long idPropuesta);

    Optional<PropuestaAdjunto> findByIdAdjuntoAndPropuesta_IdPropuesta(Long idAdjunto, Long idPropuesta);

    void deleteAllByPropuesta_IdPropuesta(Long idPropuesta);
}
