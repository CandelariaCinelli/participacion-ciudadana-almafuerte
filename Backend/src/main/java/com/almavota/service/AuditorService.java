package com.almavota.service;

import com.almavota.entity.Auditor;
import com.almavota.repository.AuditorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuditorService {
    @Autowired
    private AuditorRepository auditorRepo;

    public List<Auditor> traerAuditores() {
        return auditorRepo.findAll();
    }

    public Auditor traerAuditor(Long id) {
        return auditorRepo.findById(id).orElse(null);
    }

    public void crearAuditor(Auditor auditor) {
        auditorRepo.save(auditor);
    }

    public void eliminarAuditor(Long id) {
        auditorRepo.deleteById(id);
    }

    public void editarAuditor(Long id, Auditor auditor) {

        Auditor aud = this.traerAuditor(id);

        aud.setNombre(auditor.getNombre());
        aud.setEmail(auditor.getEmail());
        aud.setPassword(auditor.getPassword());

        auditorRepo.save(aud);
    }
}
