package com.almavota.controller;

import com.almavota.entity.Debate;
import com.almavota.service.DebateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/debates")
public class DebateController {

    @Autowired
    private DebateService debateService;

    @GetMapping("/traer")
    public List<Debate> traerDebates(){
        return debateService.traerDebates();
    }

    @GetMapping("/traer/{id}")
    public Debate traerDebate(@PathVariable Long id){
        return debateService.traerDebate(id);
    }

    @PostMapping("/crear")
    public String crearDebate(@RequestBody Debate debate){
        debateService.crearDebate(debate);
        return "Debate creado con éxito";
    }

    @DeleteMapping("/eliminar")
    public String eliminarDebate(@PathVariable Long id){
        debateService.eliminarDebate(id);
        return "Debate eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarDebate(@PathVariable Long id, @RequestBody Debate debate) {

        debateService.editarDebate(id, debate);

        return "Debate editado correctamente";
    }

}
