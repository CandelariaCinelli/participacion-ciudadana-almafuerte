package com.almavota.controller;

import com.almavota.dto.ParticipacionDTO;
import com.almavota.service.ParticipacionService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/participaciones")
public class ParticipacionController {
    private final ParticipacionService participacionService;

    public ParticipacionController(ParticipacionService participacionService) {
        this.participacionService = participacionService;
    }

    @GetMapping("/mias")
    public List<ParticipacionDTO> mias(Authentication authentication) {
        return participacionService.mias(authentication.getName());
    }
}
