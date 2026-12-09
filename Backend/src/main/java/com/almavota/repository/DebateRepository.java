package com.almavota.repository;

import com.almavota.entity.Debate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DebateRepository extends JpaRepository<Debate,Long> {
    // Serializa votación, edición y eliminación del mismo debate.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Debate d WHERE d.idDebate = :id")
    Optional<Debate> findByIdForUpdate(@Param("id") Long id);
}
