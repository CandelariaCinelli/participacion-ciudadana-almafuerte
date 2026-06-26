package com.almavota.controller;

import com.almavota.entity.Comentario;
import com.almavota.service.ComentarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/comentarios")
public class ComentarioController {

    @Autowired
    private ComentarioService comentarioService;

    @GetMapping("/traer")
    public List<Comentario> traerComentario(){
        return comentarioService.traerComentarios();
    }

    @GetMapping("/traer/{id}")
    public Comentario traerComentarioById(@PathVariable Long id){
        return comentarioService.traerComentario(id);
    }

    @PostMapping("/crear")
    public String crearComentario(@RequestBody Comentario comentario){
        comentarioService.crearComentario(comentario);
        return "Comentario creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarComentario(@PathVariable Long id){
        comentarioService.eliminarComentario(id);
        return "Comentario eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarComentario(@PathVariable Long id, @RequestBody Comentario comentario){
        comentarioService.editarComentario(id, comentario);
        return "Comentario editado con éxito";
    }
}
