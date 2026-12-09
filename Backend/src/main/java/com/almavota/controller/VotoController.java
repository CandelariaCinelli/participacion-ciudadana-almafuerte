package com.almavota.controller;

import com.almavota.dto.VotoRequestDTO;
import com.almavota.dto.VotoResponseDTO;
import com.almavota.service.VotoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/votos")
public class VotoController {
    private final VotoService votoService;

    public VotoController(VotoService votoService) {
        this.votoService = votoService;
    }

    @PostMapping("/propuesta")
    public ResponseEntity<VotoResponseDTO> votarPropuesta(
            @RequestBody VotoRequestDTO dto,
            Authentication authentication) {

        return ResponseEntity.ok(
                votoService.votarPropuestaPorCorreo(authentication.getName(), dto.getIdPropuesta(), dto.getVoto()));
    }

    @PostMapping("/debate")
    public ResponseEntity<VotoResponseDTO> votarDebate(
            @RequestBody VotoRequestDTO dto,
            Authentication authentication) {

        return ResponseEntity.ok(
                votoService.votarDebatePorCorreo(authentication.getName(), dto.getIdDebate(), dto.getVoto()));
    }
}
