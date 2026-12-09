package com.almavota.service;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.entity.Auditor;
import com.almavota.enums.TipoRol;
import com.almavota.repository.AuditorRepository;
import com.almavota.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditorServiceTest {
    @Mock private AuditorRepository auditorRepo;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private AuditorService servicio;

    @Test
    void creaUnAuditorConRolAuditorYContrasenaCodificada() {
        when(passwordEncoder.encode("clave-auditora-segura")).thenReturn("hash-auditor");
        ArgumentCaptor<Auditor> guardado = ArgumentCaptor.forClass(Auditor.class);

        servicio.crearAuditor(new DatosCuentaDTO("Auditora QA", "auditora@example.test", "clave-auditora-segura"));

        verify(auditorRepo).save(guardado.capture());
        assertThat(guardado.getValue().getRol()).isEqualTo(TipoRol.AUDITOR);
        assertThat(guardado.getValue().getPassword()).isEqualTo("hash-auditor");
    }

    @Test
    void rechazaUnaContrasenaDeOnceCaracteresConBadRequest() {
        assertStatus(() -> servicio.crearAuditor(
                new DatosCuentaDTO("Auditora QA", "auditora@example.test", "clave-corta")), HttpStatus.BAD_REQUEST);
        verify(auditorRepo, never()).save(any());
    }

    @Test
    void rechazaUnCorreoYaRegistradoConConflicto() {
        when(usuarioRepository.findByEmail("auditora@example.test")).thenReturn(Optional.of(new Auditor()));

        assertStatus(() -> servicio.crearAuditor(
                new DatosCuentaDTO("Auditora QA", "auditora@example.test", "clave-auditora-segura")), HttpStatus.CONFLICT);
        verify(auditorRepo, never()).save(any());
    }

    @Test
    void informaAuditorInexistenteAlEditar() {
        when(auditorRepo.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.editarAuditor(
                99L, new DatosCuentaDTO("Nombre", "nuevo@example.test", null)), HttpStatus.NOT_FOUND);
    }

    @Test
    void editaLaContrasenaSoloCuandoSeIndicaUnaValida() {
        Auditor existente = new Auditor();
        existente.setIdUsuario(3L);
        existente.setPassword("hash-anterior");
        when(auditorRepo.findById(3L)).thenReturn(Optional.of(existente));
        when(passwordEncoder.encode("clave-auditora-nueva")).thenReturn("hash-nuevo");

        servicio.editarAuditor(3L, new DatosCuentaDTO("Auditora", "auditora@example.test", "clave-auditora-nueva"));

        assertThat(existente.getPassword()).isEqualTo("hash-nuevo");
        verify(auditorRepo).save(existente);
    }

    @Test
    void eliminaUnAuditorExistenteYRechazaUnoInexistente() {
        when(auditorRepo.existsById(3L)).thenReturn(true);
        when(auditorRepo.existsById(99L)).thenReturn(false);

        servicio.eliminarAuditor(3L);
        assertStatus(() -> servicio.eliminarAuditor(99L), HttpStatus.NOT_FOUND);

        verify(auditorRepo).deleteById(3L);
        verify(auditorRepo, never()).deleteById(99L);
    }

    private void assertStatus(Runnable accion, HttpStatus estadoEsperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(estadoEsperado));
    }
}
