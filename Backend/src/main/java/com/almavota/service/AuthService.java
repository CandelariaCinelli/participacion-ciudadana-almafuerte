package com.almavota.service;

import com.almavota.dto.AuthResponseDTO;
import com.almavota.dto.LoginRequestDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Usuario;
import com.almavota.enums.TipoRol;
import com.almavota.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    public AuthResponseDTO registrar(RegistroRequestDTO request) {

        Ciudadano ciudadano = new Ciudadano();

        ciudadano.setNombre(request.getNombre());
        ciudadano.setEmail(request.getEmail());
        ciudadano.setDni(request.getDni());

        ciudadano.setPassword(passwordEncoder.encode(request.getPassword()));

        ciudadano.setRol(TipoRol.CIUDADANO);

        usuarioRepository.save(ciudadano);

        String token =
                jwtService.generarToken(
                        ciudadano.getEmail(),
                        ciudadano.getRol()
                );

        return new AuthResponseDTO(token);
    }
    public AuthResponseDTO login(LoginRequestDTO request) {

        Usuario usuario =
                usuarioRepository.findByEmail(
                                request.getEmail())
                        .orElseThrow();

        boolean coincide =
                passwordEncoder.matches(
                        request.getPassword(),
                        usuario.getPassword());

        if (!coincide) {
            throw new RuntimeException(
                    "Credenciales incorrectas");
        }

        String token =
                jwtService.generarToken(
                        usuario.getEmail(),
                        usuario.getRol()
                );

        return new AuthResponseDTO(token);
    }
}
