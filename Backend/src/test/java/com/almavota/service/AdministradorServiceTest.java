package com.almavota.service;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.entity.Administrador;
import com.almavota.entity.Ciudadano;
import com.almavota.enums.TipoRol;
import com.almavota.repository.AdministradorRepository;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdministradorServiceTest {
    @Mock private AdministradorRepository administradorRepo;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private AdministradorService servicio;

    @Test
    void creaUnAdministradorConContrasenaCodificadaYRolAdministrador() {
        when(passwordEncoder.encode("clave-admin-segura")).thenReturn("hash-admin");
        ArgumentCaptor<Administrador> guardado = ArgumentCaptor.forClass(Administrador.class);

        servicio.crearAdministrador(new DatosCuentaDTO("Admin QA", "Admin@Example.test", "clave-admin-segura"));

        verify(administradorRepo).save(guardado.capture());
        assertThat(guardado.getValue().getEmail()).isEqualTo("admin@example.test");
        assertThat(guardado.getValue().getPassword()).isEqualTo("hash-admin");
        assertThat(guardado.getValue().getRol()).isEqualTo(TipoRol.ADMINISTRADOR);
    }

    @Test
    void rechazaUnaContrasenaDeOnceCaracteresConBadRequest() {
        assertStatus(() -> servicio.crearAdministrador(
                new DatosCuentaDTO("Admin QA", "admin@example.test", "clave-corta")), HttpStatus.BAD_REQUEST);
        verify(administradorRepo, never()).save(any());
    }

    @Test
    void rechazaUnCorreoYaRegistradoConConflicto() {
        when(usuarioRepository.findByEmail("ciudadano@example.test")).thenReturn(Optional.of(new Ciudadano()));

        assertStatus(() -> servicio.crearAdministrador(
                new DatosCuentaDTO("Admin QA", "ciudadano@example.test", "clave-admin-segura")), HttpStatus.CONFLICT);
        verify(administradorRepo, never()).save(any());
    }

    @Test
    void consultaLosAdministradoresRegistrados() {
        Administrador admin = new Administrador();
        when(administradorRepo.findAll()).thenReturn(List.of(admin));

        assertThat(servicio.traerAdministradores()).containsExactly(admin);
    }

    @Test
    void devuelveNuloAlConsultarUnAdministradorInexistente() {
        when(administradorRepo.findById(99L)).thenReturn(Optional.empty());

        assertThat(servicio.traerAdministrador(99L)).isNull();
    }

    @Test
    void editaElNombreYElCorreoSinCambiarLaContrasenaSiVieneVacia() {
        Administrador existente = new Administrador();
        existente.setIdUsuario(5L);
        existente.setPassword("hash-anterior");
        when(administradorRepo.findById(5L)).thenReturn(Optional.of(existente));

        servicio.editarAdministrador(5L, new DatosCuentaDTO("Nombre nuevo", "nuevo@example.test", "  "));

        assertThat(existente.getNombre()).isEqualTo("Nombre nuevo");
        assertThat(existente.getEmail()).isEqualTo("nuevo@example.test");
        assertThat(existente.getPassword()).isEqualTo("hash-anterior");
        verify(administradorRepo).save(existente);
    }

    @Test
    void rechazaEditarLaContrasenaConUnaValorInvalido() {
        Administrador existente = new Administrador();
        existente.setIdUsuario(5L);
        when(administradorRepo.findById(5L)).thenReturn(Optional.of(existente));

        assertStatus(() -> servicio.editarAdministrador(
                5L, new DatosCuentaDTO("Nombre", "nuevo@example.test", "corta")), HttpStatus.BAD_REQUEST);
        verify(administradorRepo, never()).save(any());
    }

    @Test
    void informaAdministradorInexistenteAlEditar() {
        when(administradorRepo.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.editarAdministrador(
                99L, new DatosCuentaDTO("Nombre", "nuevo@example.test", null)), HttpStatus.NOT_FOUND);
    }

    @Test
    void eliminaUnAdministradorExistente() {
        when(administradorRepo.existsById(5L)).thenReturn(true);

        servicio.eliminarAdministrador(5L);

        verify(administradorRepo).deleteById(5L);
    }

    @Test
    void informaAdministradorInexistenteAlEliminar() {
        when(administradorRepo.existsById(99L)).thenReturn(false);

        assertStatus(() -> servicio.eliminarAdministrador(99L), HttpStatus.NOT_FOUND);
        verify(administradorRepo, never()).deleteById(any());
    }

    private void assertStatus(Runnable accion, HttpStatus estadoEsperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(estadoEsperado));
    }
}
