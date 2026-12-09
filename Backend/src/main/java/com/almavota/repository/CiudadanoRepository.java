package com.almavota.repository;

import com.almavota.entity.Ciudadano;
import com.almavota.enums.EstadoVerificacion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CiudadanoRepository extends JpaRepository<Ciudadano,Long> {
    Optional<Ciudadano> findByEmail(String email);

    List<Ciudadano> findAllByEstadoVerificacionOrderByFechaRegistroAsc(EstadoVerificacion estado);

    List<Ciudadano> findAllByOrderByFechaRegistroDesc();

    long countByEstadoVerificacion(EstadoVerificacion estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Ciudadano c WHERE c.idUsuario = :id")
    Optional<Ciudadano> findByIdForUpdate(@Param("id") Long id);
}
