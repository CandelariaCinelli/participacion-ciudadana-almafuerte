package com.almavota.service;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.enums.TipoRol;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.repository.AdministradorRepository;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.HistorialVerificacionRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CiudadanoServiceTest {
    @Mock private CiudadanoRepository ciudadanoRepository;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AdministradorRepository administradorRepository;
    @Mock private HistorialVerificacionRepository historialRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private ParticipacionDebateRepository participacionDebateRepository;
    @InjectMocks private CiudadanoService servicio;

    @Test
    void asignaElRolCiudadanoYGuardaLaContrasenaCodificada() {
        RegistroRequestDTO solicitud = new RegistroRequestDTO(
                "Ciudadano QA", "12345678", "ciudadano@example.test", "clave-segura");
        when(passwordEncoder.encode("clave-segura")).thenReturn("hash-seguro");
        ArgumentCaptor<Ciudadano> ciudadanoGuardado = ArgumentCaptor.forClass(Ciudadano.class);

        servicio.crearCiudadano(solicitud);

        verify(ciudadanoRepository).saveAndFlush(ciudadanoGuardado.capture());
        assertThat(ciudadanoGuardado.getValue().getRol()).isEqualTo(TipoRol.CIUDADANO);
        assertThat(ciudadanoGuardado.getValue().getPassword()).isEqualTo("hash-seguro");
        assertThat(ciudadanoGuardado.getValue().getEmail()).isEqualTo(solicitud.getEmail());
        assertThat(ciudadanoGuardado.getValue().getEstadoVerificacion()).isEqualTo(EstadoVerificacion.PENDIENTE);
    }

    @Test
    void rechazaLaCreacionConContrasenaDeOnceCaracteres() {
        RegistroRequestDTO solicitud = new RegistroRequestDTO(
                "Ciudadano QA", "12345678", "ciudadano@example.test", "clave-corta");

        assertStatus(() -> servicio.crearCiudadano(solicitud), HttpStatus.BAD_REQUEST);
        verify(ciudadanoRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazaCorreoYaRegistradoSinGuardarOtraCuenta() {
        RegistroRequestDTO solicitud = new RegistroRequestDTO(
                "Ciudadano QA", "12345678", "ciudadano@example.test", "clave-segura-12");
        when(usuarioRepository.findByEmail("ciudadano@example.test")).thenReturn(Optional.of(new Ciudadano()));

        assertStatus(() -> servicio.crearCiudadano(solicitud), HttpStatus.CONFLICT);
        verify(ciudadanoRepository, never()).saveAndFlush(any());
    }

    @Test
    void traduceUnDniDuplicadoAConflictoEnVezDeErrorInterno() {
        RegistroRequestDTO solicitud = new RegistroRequestDTO(
                "Ciudadano QA", "12345678", "ciudadano@example.test", "clave-segura-12");
        doThrow(new DataIntegrityViolationException("dni duplicado"))
                .when(ciudadanoRepository).saveAndFlush(any(Ciudadano.class));

        assertStatus(() -> servicio.crearCiudadano(solicitud), HttpStatus.CONFLICT);
    }

    @Test
    void editaSoloDatosPersonalesSinTocarRolNiVerificacion() {
        Ciudadano existente = new Ciudadano();
        existente.setIdUsuario(7L);
        existente.setRol(TipoRol.CIUDADANO);
        existente.setEstadoVerificacion(EstadoVerificacion.PENDIENTE);
        existente.setEmail("vieja@example.test");
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(existente));
        when(passwordEncoder.encode("nueva-clave-segura")).thenReturn("hash-nuevo");

        servicio.editarCiudadano(7L, new DatosCuentaDTO("Nueva", "nueva@example.test", "nueva-clave-segura"));

        verify(ciudadanoRepository).save(existente);
        assertThat(existente.getNombre()).isEqualTo("Nueva");
        assertThat(existente.getEmail()).isEqualTo("nueva@example.test");
        assertThat(existente.getPassword()).isEqualTo("hash-nuevo");
        assertThat(existente.getRol()).isEqualTo(TipoRol.CIUDADANO);
        assertThat(existente.getEstadoVerificacion()).isEqualTo(EstadoVerificacion.PENDIENTE);
    }

    @Test
    void rechazaLaEdicionConContrasenaInvalidaSinGuardarCambios() {
        Ciudadano existente = new Ciudadano();
        existente.setIdUsuario(7L);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(existente));

        assertStatus(() -> servicio.editarCiudadano(
                7L, new DatosCuentaDTO("Nueva", "nueva@example.test", "corta")), HttpStatus.BAD_REQUEST);
        verify(ciudadanoRepository, never()).save(any());
    }

    @Test
    void rechazaEditarUnCorreoQueYaPerteneceAOtraCuenta() {
        Ciudadano existente = new Ciudadano();
        existente.setIdUsuario(7L);
        Ciudadano otra = new Ciudadano();
        otra.setIdUsuario(8L);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(existente));
        when(usuarioRepository.findByEmail("otra@example.test")).thenReturn(Optional.of(otra));

        assertStatus(() -> servicio.editarCiudadano(
                7L, new DatosCuentaDTO("Nueva", "otra@example.test", null)), HttpStatus.CONFLICT);
        verify(ciudadanoRepository, never()).save(any());
    }

    @Test
    void informaCiudadanoInexistenteAlEditar() {
        when(ciudadanoRepository.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.editarCiudadano(
                99L, new DatosCuentaDTO("Nueva", "nueva@example.test", null)), HttpStatus.NOT_FOUND);
    }

    @Test
    void eliminaElCiudadanoSinParticipaciones() {
        when(participacionRepository.countByCiudadano_IdUsuario(7L)).thenReturn(0L);
        when(participacionDebateRepository.countByCiudadano_IdUsuario(7L)).thenReturn(0L);

        servicio.eliminarCiudadano(7L);

        verify(ciudadanoRepository).deleteById(7L);
    }

    @Test
    void rechazaEliminarCiudadanoConParticipacionEnPropuesta() {
        when(participacionRepository.countByCiudadano_IdUsuario(7L)).thenReturn(1L);

        assertConflicto(7L);
        verify(ciudadanoRepository, never()).deleteById(any());
    }

    @Test
    void rechazaEliminarCiudadanoConParticipacionEnDebate() {
        when(participacionRepository.countByCiudadano_IdUsuario(7L)).thenReturn(0L);
        when(participacionDebateRepository.countByCiudadano_IdUsuario(7L)).thenReturn(2L);

        assertConflicto(7L);
        verify(ciudadanoRepository, never()).deleteById(any());
    }

    @Test
    void traduceLaViolacionDeIntegridadReferencialAConflicto() {
        when(participacionRepository.countByCiudadano_IdUsuario(7L)).thenReturn(0L);
        when(participacionDebateRepository.countByCiudadano_IdUsuario(7L)).thenReturn(0L);
        doThrow(new DataIntegrityViolationException("fk")).when(ciudadanoRepository).deleteById(7L);

        assertConflicto(7L);
    }

    private void assertConflicto(Long id) {
        assertThatThrownBy(() -> servicio.eliminarCiudadano(id))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).contains("participaciones");
                });
    }

    private void assertStatus(Runnable accion, HttpStatus estadoEsperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(estadoEsperado));
    }
}
