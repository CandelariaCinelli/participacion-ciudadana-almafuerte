package com.almavota.service;

import com.almavota.entity.Debate;
import com.almavota.repository.DebateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DebateService {
    @Autowired
    private DebateRepository debateRepo;

    public List<Debate> traerDebates() {
        return debateRepo.findAll();
    }

    public Debate traerDebate(Long id) {
        return debateRepo.findById(id).orElse(null);
    }

    public void crearDebate(Debate debate) {
        debateRepo.save(debate);
    }

    public void eliminarDebate(Long id) {
        debateRepo.deleteById(id);
    }

    public void editarDebate(Long id, Debate debate) {

        Debate deb = this.traerDebate(id);

        deb.setTitulo(debate.getTitulo());
        deb.setDescripcion(debate.getDescripcion());
        deb.setFechaCreacion(debate.getFechaCreacion());

        debateRepo.save(deb);
    }
}
