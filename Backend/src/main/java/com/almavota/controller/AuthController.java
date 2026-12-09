package com.almavota.controller;

import com.almavota.dto.AuthResponseDTO;
import com.almavota.dto.LoginRequestDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro")
    public AuthResponseDTO register(
            @jakarta.validation.Valid @RequestBody RegistroRequestDTO request) {

        return authService.registrar(request);
    }

    /** El origen se toma de la conexión; no se confía en cabeceras de proxy no verificadas. */
    @PostMapping("/login")
    public AuthResponseDTO login(
            @RequestBody LoginRequestDTO request,
            HttpServletRequest httpRequest) {

        return authService.login(request, httpRequest.getRemoteAddr());
    }
}
