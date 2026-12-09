package com.almavota.repository;

import com.almavota.entity.Comentario;
import com.almavota.enums.TipoContenido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComentarioRepository extends JpaRepository<Comentario,Long> {
    List<Comentario> findAllByTipoContenidoAndIdContenidoOrderByFechaDesc(
            TipoContenido tipoContenido,
            Long idContenido
    );
}
