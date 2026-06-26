package com.almavota.repository;

import com.almavota.entity.Propuesta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PropuestaRepository extends JpaRepository<Propuesta,Long> {
}
