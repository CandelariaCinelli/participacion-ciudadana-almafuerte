package com.almavota.repository;

import com.almavota.entity.Propuesta;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PropuestaRepository extends JpaRepository<Propuesta,Long> {
    //Indica a JPA/Hibernate que solicite a la base de datos un bloqueo exclusivo de escritura sobre la fila correspondiente a la propuesta con el ID dado. 
    // Esto se utiliza para evitar condiciones de carrera al actualizar la propuesta.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    //Define una consulta JPQL sobre la entidad
    @Query("SELECT p FROM Propuesta p WHERE p.idPropuesta = :id")
    Optional<Propuesta> findByIdForUpdate(@Param("id") Long id);
}
