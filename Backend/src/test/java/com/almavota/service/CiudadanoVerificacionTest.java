package com.almavota.service;

import com.almavota.dto.ResolucionVerificacionRequestDTO;
import com.almavota.entity.Administrador;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.HistorialVerificacion;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.repository.AdministradorRepository;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.HistorialVerificacionRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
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

/** Reglas de verificación de ciudadanos: resolución, historial y estado. */
@ExtendWith(MockitoExtension.class)
class CiudadanoVerificacionTest {
    @Mock private CiudadanoRepository ciudadanoRepo;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AdministradorRepository administradorRepository;
    @Mock private HistorialVerificacionRepository historialRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private ParticipacionDebateRepository participacionDebateRepository;
    @InjectMocks private CiudadanoService servicio;

    @Test
    void verificaUnaSolicitudPendienteYRegistraSuAuditoria() {
        Ciudadano ciudadano = pendiente(7L);
        Administrador admin = administrador();
        when(administradorRepository.findByEmail("admin@example.test")).thenReturn(Optional.of(admin));
        when(ciudadanoRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(ciudadano));

        servicio.resolver(7L, resolucion(EstadoVerificacion.VERIFICADO, null), "admin@example.test");

        assertThat(ciudadano.getEstadoVerificacion()).isEqualTo(EstadoVerificacion.VERIFICADO);
        assertThat(ciudadano.getMotivoRechazo()).isNull();
        assertThat(ciudadano.getAdministradorResolucion()).isSameAs(admin);
        ArgumentCaptor<HistorialVerificacion> historial = ArgumentCaptor.forClass(HistorialVerificacion.class);
        verify(historialRepository).save(historial.capture());
        assertThat(historial.getValue().getEstadoAnterior()).isEqualTo(EstadoVerificacion.PENDIENTE);
        assertThat(historial.getValue().getEstadoNuevo()).isEqualTo(EstadoVerificacion.VERIFICADO);
    }

    @Test
    void rechazaConMotivoObligatorio() {
        assertStatus(() -> servicio.resolver(7L, resolucion(EstadoVerificacion.RECHAZADO, "   "), "admin@example.test"),
                HttpStatus.BAD_REQUEST);
        verify(ciudadanoRepo, never()).save(any());
    }

    @Test
    void rechazaUnMotivoDeMasDeQuinientosCaracteres() {
        assertStatus(() -> servicio.resolver(7L,
                resolucion(EstadoVerificacion.RECHAZADO, "x".repeat(501)), "admin@example.test"),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void soloAceptaComoResolucionVerificadoORechazado() {
        assertStatus(() -> servicio.resolver(7L, resolucion(EstadoVerificacion.PENDIENTE, null), "admin@example.test"),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void noResuelveUnaSolicitudYaResuelta() {
        Ciudadano ciudadano = pendiente(7L);
        ciudadano.setEstadoVerificacion(EstadoVerificacion.VERIFICADO);
        when(administradorRepository.findByEmail("admin@example.test")).thenReturn(Optional.of(administrador()));
        when(ciudadanoRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(ciudadano));

        assertStatus(() -> servicio.resolver(7L, resolucion(EstadoVerificacion.RECHAZADO, "Dato incompleto"),
                "admin@example.test"), HttpStatus.CONFLICT);
        verify(historialRepository, never()).save(any());
    }

    @Test
    void rechazaResolverSiElAdministradorNoExiste() {
        when(administradorRepository.findByEmail("fantasma@example.test")).thenReturn(Optional.empty());

        assertStatus(() -> servicio.resolver(7L, resolucion(EstadoVerificacion.VERIFICADO, null),
                "fantasma@example.test"), HttpStatus.FORBIDDEN);
    }

    @Test
    void informaCiudadanoInexistenteAlResolver() {
        when(administradorRepository.findByEmail("admin@example.test")).thenReturn(Optional.of(administrador()));
        when(ciudadanoRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.resolver(99L, resolucion(EstadoVerificacion.VERIFICADO, null),
                "admin@example.test"), HttpStatus.NOT_FOUND);
    }

    @Test
    void filtraLasSolicitudesPorEstadoCuandoSeIndica() {
        when(ciudadanoRepo.findAllByEstadoVerificacionOrderByFechaRegistroAsc(EstadoVerificacion.PENDIENTE))
                .thenReturn(List.of(pendiente(7L)));

        assertThat(servicio.solicitudes(EstadoVerificacion.PENDIENTE)).hasSize(1);
    }

    @Test
    void consultaElEstadoDelCiudadanoAutenticado() {
        Ciudadano ciudadano = pendiente(7L);
        when(ciudadanoRepo.findByEmail("ciudadano@example.test")).thenReturn(Optional.of(ciudadano));

        assertThat(servicio.estadoActual("ciudadano@example.test").getEstadoVerificacion())
                .isEqualTo(EstadoVerificacion.PENDIENTE);
    }

    @Test
    void rechazaElEstadoDeUnUsuarioSinCiudadanoAsociado() {
        when(ciudadanoRepo.findByEmail("fantasma@example.test")).thenReturn(Optional.empty());

        assertStatus(() -> servicio.estadoActual("fantasma@example.test"), HttpStatus.FORBIDDEN);
    }

    @Test
    void historialDeCiudadanoInexistenteRespondeNotFound() {
        when(ciudadanoRepo.existsById(99L)).thenReturn(false);

        assertStatus(() -> servicio.historial(99L), HttpStatus.NOT_FOUND);
    }

    @Test
    void resumenCuentaLasSolicitudesPorEstado() {
        when(ciudadanoRepo.countByEstadoVerificacion(EstadoVerificacion.PENDIENTE)).thenReturn(4L);
        when(ciudadanoRepo.countByEstadoVerificacion(EstadoVerificacion.VERIFICADO)).thenReturn(2L);
        when(ciudadanoRepo.countByEstadoVerificacion(EstadoVerificacion.RECHAZADO)).thenReturn(1L);

        var resumen = servicio.resumenVerificaciones();

        assertThat(resumen.getPendientes()).isEqualTo(4L);
        assertThat(resumen.getVerificados()).isEqualTo(2L);
        assertThat(resumen.getRechazados()).isEqualTo(1L);
    }

    private ResolucionVerificacionRequestDTO resolucion(EstadoVerificacion estado, String motivo) {
        ResolucionVerificacionRequestDTO dto = new ResolucionVerificacionRequestDTO();
        dto.setEstado(estado);
        dto.setMotivo(motivo);
        return dto;
    }

    private Ciudadano pendiente(Long id) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setIdUsuario(id);
        ciudadano.setNombre("Ciudadana QA");
        ciudadano.setEmail("ciudadano@example.test");
        ciudadano.setEstadoVerificacion(EstadoVerificacion.PENDIENTE);
        return ciudadano;
    }

    private Administrador administrador() {
        Administrador admin = new Administrador();
        admin.setNombre("Admin QA");
        admin.setEmail("admin@example.test");
        return admin;
    }

    private void assertStatus(Runnable accion, HttpStatus estadoEsperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(estadoEsperado));
    }
}
