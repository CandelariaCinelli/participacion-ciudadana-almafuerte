package com.almavota.service;

import com.almavota.dto.LoginRequestDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.enums.TipoRol;
import com.almavota.repository.UsuarioRepository;
import com.almavota.security.LimitadorIntentosLogin;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Comprueba que el login ejecuta BCrypt en ambos caminos (cuenta existente e inexistente).
 * No mide tiempos: el criterio de aceptación es la verificación de la contraseña, no la duración.
 */
class AuthServiceMitigacionEnumeracionTest {

    private static final String CORREO = "ciudadana@example.test";
    private static final String CLAVE = "clave-segura-12";

    @Test
    void cuentaInexistenteEjecutaBCryptContraUnHashFicticioDelMismoCosto() {
        BCryptPasswordEncoder encoder = spy(new BCryptPasswordEncoder());
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findByEmail(anyString())).thenReturn(Optional.empty());
        AuthService servicio = servicio(usuarios, encoder);

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO(CORREO, CLAVE), "10.0.0.1"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));

        ArgumentCaptor<String> hashComparado = ArgumentCaptor.forClass(String.class);
        verify(encoder, times(1)).matches(eq(CLAVE), hashComparado.capture());
        assertThat(hashComparado.getValue()).startsWith("$2").contains("$10$");
    }

    @Test
    void cuentaExistenteConClaveIncorrectaEjecutaBCryptContraSuPropioHash() {
        BCryptPasswordEncoder encoder = spy(new BCryptPasswordEncoder());
        String hashReal = encoder.encode("otra-clave-segura-1");
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(ciudadano(hashReal)));
        AuthService servicio = servicio(usuarios, encoder);

        assertThatThrownBy(() -> servicio.login(new LoginRequestDTO(CORREO, CLAVE), "10.0.0.2"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(encoder, times(1)).matches(CLAVE, hashReal);
    }

    @Test
    void ambasRespuestasFallidasSonGenericasYSinDetalleDeExistencia() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        when(usuarios.findByEmail(CORREO)).thenReturn(Optional.of(ciudadano(encoder.encode("otra-clave-segura-1"))));
        when(usuarios.findByEmail("inexistente@example.test")).thenReturn(Optional.empty());
        AuthService servicio = servicio(usuarios, encoder);

        ResponseStatusException conCuenta = capturarFallo(servicio, CORREO);
        ResponseStatusException sinCuenta = capturarFallo(servicio, "inexistente@example.test");

        assertThat(conCuenta.getStatusCode()).isEqualTo(sinCuenta.getStatusCode());
        assertThat(conCuenta.getReason()).isEqualTo(sinCuenta.getReason());
    }

    private static ResponseStatusException capturarFallo(AuthService servicio, String correo) {
        try {
            servicio.login(new LoginRequestDTO(correo, "clave-incorrecta-1"), "10.0.0.3");
        } catch (ResponseStatusException error) {
            return error;
        }
        throw new AssertionError("Se esperaba un fallo de autenticación");
    }

    private static AuthService servicio(UsuarioRepository usuarios, PasswordEncoder encoder) {
        return new AuthService(usuarios, encoder, mock(JwtService.class), mock(LimitadorIntentosLogin.class));
    }

    private static Ciudadano ciudadano(String hash) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setEmail(CORREO);
        ciudadano.setNombre("Ciudadana de prueba");
        ciudadano.setPassword(hash);
        ciudadano.setRol(TipoRol.CIUDADANO);
        return ciudadano;
    }
}
