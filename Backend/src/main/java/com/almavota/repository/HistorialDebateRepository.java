package com.almavota.repository;

import com.almavota.entity.HistorialDebate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialDebateRepository extends JpaRepository<HistorialDebate, Long> {
    List<HistorialDebate> findAllByDebate_IdDebateOrderByFechaHoraDesc(Long idDebate);
}
