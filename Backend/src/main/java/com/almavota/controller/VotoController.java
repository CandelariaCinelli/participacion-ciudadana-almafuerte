package com.almavota.controller;

import com.almavota.dto.VotoRequestDTO;
import com.almavota.dto.VotoResponseDTO;
import com.almavota.entity.Voto;
import com.almavota.service.VotoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/votos")
public class VotoController {
    @Autowired
    private VotoService votoService;

    @GetMapping("/traer")
    public List<Voto> traerVotos(){
        return votoService.traerVotos();
    }

    @GetMapping("/traer/{id}")
    public Voto traerVotoById(@PathVariable Long id){
        return votoService.traerVoto(id);
    }

    @PostMapping("/propuesta")
    public ResponseEntity<VotoResponseDTO> votarPropuesta(
            @RequestBody VotoRequestDTO dto){

        return ResponseEntity.ok(
                votoService.votarPropuesta(dto.getIdUsuario(),dto.getIdPropuesta(),dto.getVoto()));
    }
    @PostMapping("/debate")
    public ResponseEntity<VotoResponseDTO> votarDebate(
            @RequestBody VotoRequestDTO dto){

        return ResponseEntity.ok(
                votoService.votarDebate(dto.getIdUsuario(),dto.getIdDebate(),dto.getVoto()));
    }


    @DeleteMapping("/eliminar/{id}")
    public String eliminarVoto(@PathVariable Long id){
        votoService.eliminarVoto(id);
        return "Voto eliminado correctamente";
    }
}
