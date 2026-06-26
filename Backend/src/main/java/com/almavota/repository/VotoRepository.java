package com.almavota.repository;

import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.entity.Usuario;
import com.almavota.entity.Voto;
import com.almavota.enums.TipoVoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VotoRepository extends JpaRepository<Voto,Long> {
    // Verificar si el ciudadano ya votó en una propuesta
    @Query("SELECT COUNT(v) > 0 FROM Voto v WHERE v.ciudadano = :ciudadano AND v.propuesta = :propuesta")
    boolean existsByCiudadanoAndPropuesta(@Param("ciudadano") Usuario ciudadano,
                                          @Param("propuesta") Propuesta propuesta);

    // Verificar si el ciudadano ya votó en  debate
    @Query("SELECT COUNT(v) > 0 FROM Voto v WHERE v.ciudadano = :ciudadano AND v.debate = :debate")
    boolean existsByCiudadanoAndDebate(@Param("ciudadano") Usuario ciudadano,
                                       @Param("debate") Debate debate);
    // PROPUESTAS
    List<Voto> findByPropuesta_idPropuesta(Long idPropuesta);
    Long countByPropuesta_IdPropuestaAndVoto(Long idPropuesta, TipoVoto voto);

    // DEBATES
    List<Voto> findByDebate_idDebate(Long idDebate);
    Long countByDebate_idDebateAndVoto(Long idDebate, TipoVoto voto);

}
