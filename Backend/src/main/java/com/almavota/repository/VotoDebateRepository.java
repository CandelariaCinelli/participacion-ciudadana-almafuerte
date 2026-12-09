package com.almavota.repository;

import com.almavota.entity.VotoDebate;
import com.almavota.enums.TipoVoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VotoDebateRepository extends JpaRepository<VotoDebate, Long> {
    long countByDebate_IdDebateAndVoto(Long idDebate, TipoVoto voto);

    boolean existsByDebate_IdDebate(Long idDebate);
}
