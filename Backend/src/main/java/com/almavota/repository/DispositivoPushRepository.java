package com.almavota.repository;

import com.almavota.entity.DispositivoPush;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DispositivoPushRepository extends JpaRepository<DispositivoPush, Long> {
    Optional<DispositivoPush> findByToken(String token);
}
