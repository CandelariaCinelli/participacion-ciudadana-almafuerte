package com.almavota.controller;

import com.almavota.dto.AuthResponseDTO;
import com.almavota.dto.LoginRequestDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    @PostMapping("/registro")
    public AuthResponseDTO register(
            @RequestBody RegistroRequestDTO request) {

        return authService.registrar(request);
    }

    @PostMapping("/login")
    public AuthResponseDTO login(
            @RequestBody LoginRequestDTO request) {

        return authService.login(request);
    }
}
