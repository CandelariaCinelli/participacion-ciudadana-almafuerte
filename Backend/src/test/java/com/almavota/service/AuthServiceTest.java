package com.almavota.service;

import com.almavota.dto.LoginRequestDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoRol;
import com.almavota.repository.UsuarioRepository;
import com.almavota.security.LimitadorIntentosLogin;
import com.almavota.support.RelojManual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    private static final String CORREO = "ciudadano@example.test";
    private static final String ORIGEN = "203.0.113.10";
    private static final String CONTRASENA_VALIDA = "clave-segura-12";

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;

    private RelojManual reloj;
    private AuthService servicio;

    @BeforeEach
    void prepararServicio() {
        reloj = new RelojManual(Instant.parse("2026-01-01T10:00:00Z"));
        LimitadorIntentosLogin limitador = new LimitadorIntentosLogin(
                reloj, 5, 30, Duration.ofMinutes(15), Duration.ofMinutes(15), 10_000);
        servicio = new AuthService(usuarioRepository, passwordEncoder, jwtService, limitador);
    }

    @Test
    void emiteTokenConElRolDeLaCuentaAutenticada() {
        Ciudadano ciudadano = ciudadanoConHash("hash");
        when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadano));
        when(passwordEncoder.matches("secreto", "hash")).thenReturn(true);
        when(jwtService.generarToken(CORREO, TipoRol.CIUDADANO)).thenReturn("jwt-test");

        var respuesta = servicio.login(new LoginRequestDTO(CORREO, "secreto"), ORIGEN);

        assertThat(respuesta.getToken()).isEqualTo("jwt-test");
    }

    @Test
    void devuelve401AnteContrasenaIncorrecta() {
        when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadanoConHash("hash")));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO(CORREO, "incorrecta"), ORIGEN))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void devuelveLaMismaRespuestaGenericaSiLaCuentaNoExiste() {
        when(usuarioRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO("inexistente@example.test", "cualquiera"), ORIGEN))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void bloqueaLaCuentaTrasCincoFallosAunqueLaContrasenaSeaCorrecta() {
        lenient().when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadanoConHash("hash")));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);
        for (int i = 0; i < 5; i++) {
            fallarLogin(CORREO, "incorrecta");
        }

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO(CORREO, CONTRASENA_VALIDA), ORIGEN))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        verify(passwordEncoder, never()).matches(eq(CONTRASENA_VALIDA), anyString());
    }

    @Test
    void permiteEntrarNuevamenteCuandoExpiraElBloqueo() {
        when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadanoConHash("hash")));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);
        when(passwordEncoder.matches(CONTRASENA_VALIDA, "hash")).thenReturn(true);
        when(jwtService.generarToken(CORREO, TipoRol.CIUDADANO)).thenReturn("jwt-tras-bloqueo");
        for (int i = 0; i < 5; i++) {
            fallarLogin(CORREO, "incorrecta");
        }

        reloj.avanzar(Duration.ofMinutes(15));

        assertThat(servicio.login(new LoginRequestDTO(CORREO, CONTRASENA_VALIDA), ORIGEN).getToken())
                .isEqualTo("jwt-tras-bloqueo");
    }

    @Test
    void unaCuentaBloqueadaNoAfectaALasDemasCuentas() {
        lenient().when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadanoConHash("hashA")));
        when(usuarioRepository.findByEmail("otra@example.test"))
                .thenReturn(Optional.of(ciudadanoConHash("hashB", "otra@example.test")));
        when(passwordEncoder.matches("incorrecta", "hashA")).thenReturn(false);
        when(passwordEncoder.matches("incorrecta", "hashB")).thenReturn(false);
        for (int i = 0; i < 5; i++) {
            fallarLogin(CORREO, "incorrecta");
        }

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO("otra@example.test", "incorrecta"), ORIGEN))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void reiniciaElContadorTrasUnLoginCorrecto() {
        when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadanoConHash("hash")));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);
        when(passwordEncoder.matches(CONTRASENA_VALIDA, "hash")).thenReturn(true);
        when(jwtService.generarToken(CORREO, TipoRol.CIUDADANO)).thenReturn("jwt-test");
        for (int i = 0; i < 4; i++) {
            fallarLogin(CORREO, "incorrecta");
        }
        servicio.login(new LoginRequestDTO(CORREO, CONTRASENA_VALIDA), ORIGEN);

        for (int i = 0; i < 4; i++) {
            fallarLogin(CORREO, "incorrecta");
        }

        assertThat(servicio.login(new LoginRequestDTO(CORREO, CONTRASENA_VALIDA), ORIGEN).getToken())
                .isEqualTo("jwt-test");
    }

    @Test
    void bloqueaUnOrigenQueProbaMuchasCuentasSinAfectarOtroOrigen() {
        when(usuarioRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        for (int i = 0; i < 30; i++) {
            fallarLogin("cuenta" + i + "@example.test", "x", ORIGEN);
        }
        lenient().when(usuarioRepository.findByEmail(CORREO)).thenReturn(Optional.of(ciudadanoConHash("hash")));
        lenient().when(passwordEncoder.matches(CONTRASENA_VALIDA, "hash")).thenReturn(true);
        lenient().when(jwtService.generarToken(CORREO, TipoRol.CIUDADANO)).thenReturn("jwt-otro-origen");

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO(CORREO, CONTRASENA_VALIDA), ORIGEN))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(servicio.login(new LoginRequestDTO(CORREO, CONTRASENA_VALIDA), "198.51.100.7").getToken())
                .isEqualTo("jwt-otro-origen");
    }

    @Test
    void registraCiudadanoConContrasenaHasheadaYSinExponerla() {
        when(passwordEncoder.encode(CONTRASENA_VALIDA)).thenReturn("hash");
        when(usuarioRepository.existsByEmail(CORREO)).thenReturn(false);
        when(usuarioRepository.saveAndFlush(any(Ciudadano.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(jwtService.generarToken(CORREO, TipoRol.CIUDADANO)).thenReturn("jwt-test");

        var respuesta = servicio.registrar(new RegistroRequestDTO(
                "Ciudadana", "12345678", CORREO, CONTRASENA_VALIDA));

        assertThat(respuesta.getToken()).isEqualTo("jwt-test");
        verify(usuarioRepository).saveAndFlush(argThat(usuario ->
                usuario.getRol() == TipoRol.CIUDADANO
                        && "hash".equals(usuario.getPassword())
                        && ((Ciudadano) usuario).getEstadoVerificacion() == EstadoVerificacion.PENDIENTE));
    }

    @Test
    void rechazaRegistroConContrasenaDeOnceCaracteresSinGuardarNada() {
        assertThatThrownBy(() -> servicio.registrar(new RegistroRequestDTO(
                "Ciudadana", "12345678", CORREO, "clave-corta")))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        verifyNoMoreInteractions(usuarioRepository);
    }

    @Test
    void rechazaRegistroDuplicadoConConflictoSinCrearOtraCuenta() {
        when(usuarioRepository.existsByEmail(CORREO)).thenReturn(true);

        assertThatThrownBy(() -> servicio.registrar(new RegistroRequestDTO(
                "Ciudadana", "12345678", CORREO, CONTRASENA_VALIDA)))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(usuarioRepository, never()).saveAndFlush(any());
    }

    private void fallarLogin(String correo, String contrasena) {
        fallarLogin(correo, contrasena, ORIGEN);
    }

    private void fallarLogin(String correo, String contrasena, String origen) {
        try {
            servicio.login(new LoginRequestDTO(correo, contrasena), origen);
        } catch (ResponseStatusException esperado) {
            assertThat(esperado.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.TOO_MANY_REQUESTS);
        }
    }

    private Ciudadano ciudadanoConHash(String hash) {
        return ciudadanoConHash(hash, CORREO);
    }

    private Ciudadano ciudadanoConHash(String hash, String correo) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setEmail(correo);
        ciudadano.setPassword(hash);
        ciudadano.setRol(TipoRol.CIUDADANO);
        return ciudadano;
    }
}
