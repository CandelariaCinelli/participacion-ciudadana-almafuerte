package com.almavota.service;

import com.almavota.entity.Comentario;
import com.almavota.repository.ComentarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ComentarioService {
    @Autowired
    private ComentarioRepository comentarioRepo;

    public List<Comentario> traerComentarios() {
        return comentarioRepo.findAll();
    }

    public Comentario traerComentario(Long id) {
        return comentarioRepo.findById(id).orElse(null);
    }

    public void crearComentario(Comentario comentario) {
        comentarioRepo.save(comentario);
    }

    public void eliminarComentario(Long id) {
        comentarioRepo.deleteById(id);
    }

    public void editarComentario(Long id, Comentario comentario) {

        Comentario com = this.traerComentario(id);

        com.setContenido(comentario.getContenido());
        com.setFecha(comentario.getFecha());

        comentarioRepo.save(com);
    }
}
