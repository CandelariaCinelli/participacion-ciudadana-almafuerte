package com.almavota.service;

import com.almavota.dto.AuthResponseDTO;
import com.almavota.dto.LoginRequestDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Usuario;
import com.almavota.enums.TipoRol;
import com.almavota.repository.UsuarioRepository;
import com.almavota.security.LimitadorIntentosLogin;
import com.almavota.validation.CorreoElectronico;
import com.almavota.validation.PoliticaPassword;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LimitadorIntentosLogin limitadorIntentos;
    private final String hashSimulado;

    public AuthService(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LimitadorIntentosLogin limitadorIntentos
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.limitadorIntentos = limitadorIntentos;
        this.hashSimulado = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Registro público de ciudadanos. Ante un correo ya registrado responde 409 de forma explícita:
     * el contrato existente se conserva y la enumeración de cuentas se documenta en el informe de etapa.
     */
    public AuthResponseDTO registrar(RegistroRequestDTO request) {
        if (request.getNombre() == null || request.getNombre().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getDni() == null || request.getDni().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completá nombre, correo, documento y contraseña."
            );
        }
        PoliticaPassword.exigir(request.getPassword());
        String correo = CorreoElectronico.validar(request.getEmail());
        if (usuarioRepository.existsByEmail(correo) || usuarioRepository.existsByEmailIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }

        Ciudadano ciudadano = new Ciudadano();

        ciudadano.setNombre(request.getNombre());
        ciudadano.setEmail(correo);
        ciudadano.setDni(request.getDni());

        ciudadano.setPassword(passwordEncoder.encode(request.getPassword()));

        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setEstadoVerificacion(com.almavota.enums.EstadoVerificacion.PENDIENTE);

        try {
            usuarioRepository.saveAndFlush(ciudadano);
        } catch (org.springframework.dao.DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con esos datos.", error);
        }

        String token =
                jwtService.generarToken(
                        ciudadano.getEmail(),
                        ciudadano.getRol()
                );

        return new AuthResponseDTO(token);
    }

    /**
     * Autentica por correo y contraseña. Todo fallo responde 401 genérico, exista o no la cuenta.
     * Los intentos fallidos se cuentan por cuenta y por origen; un bloqueo responde 429.
     */
    public AuthResponseDTO login(LoginRequestDTO request, String origen) {
        String correoIngresado = request.getEmail() == null ? "" : request.getEmail().trim();
        String cuenta = correoIngresado.toLowerCase(Locale.ROOT);

        limitadorIntentos.exigirPermitido(cuenta, origen);

        Usuario usuario = buscarUsuario(correoIngresado).orElse(null);
        String password = request.getPassword();
        // Ambos caminos ejecutan BCrypt: con una cuenta inexistente se compara contra un hash ficticio del mismo costo.
        boolean verificado = passwordEncoder.matches(
                password == null ? "" : password,
                usuario != null ? usuario.getPassword() : hashSimulado
        );
        boolean coincide = usuario != null && password != null && verificado;

        if (!coincide) {
            limitadorIntentos.registrarFallo(cuenta, origen);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        limitadorIntentos.registrarExito(cuenta);
        String token =
                jwtService.generarToken(
                        usuario.getEmail(),
                        usuario.getRol()
                );

        return new AuthResponseDTO(token);
    }

    private Optional<Usuario> buscarUsuario(String correo) {
        return usuarioRepository.findByEmail(correo)
                .or(() -> usuarioRepository.findByEmail(correo.toLowerCase(Locale.ROOT)));
    }
}
