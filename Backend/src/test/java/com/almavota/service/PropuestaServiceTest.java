package com.almavota.service;

import com.almavota.dto.PropuestaRequestDTO;
import com.almavota.entity.Administrador;
import com.almavota.entity.HistorialPropuesta;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import com.almavota.repository.HistorialPropuestaRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.PropuestaAdjuntoRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.repository.VotoPropuestaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropuestaServiceTest {
    private static final String EMAIL_ADMIN = "admin@example.test";

    @Mock private PropuestaRepository propuestaRepo;
    @Mock private NotificacionesPushService notificacionesPushService;
    @Mock private PropuestaAdjuntoRepository propuestaAdjuntoRepository;
    @Mock private PropuestaAdjuntoService propuestaAdjuntoService;
    @Mock private VotoPropuestaRepository votoRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private HistorialPropuestaRepository historialRepository;
    @Mock private UsuarioRepository usuarioRepository;

    private PropuestaService servicio;

    @BeforeEach
    void prepararServicio() {
        servicio = new PropuestaService(propuestaRepo, notificacionesPushService, propuestaAdjuntoRepository,
                propuestaAdjuntoService, votoRepository, participacionRepository, historialRepository,
                usuarioRepository, new ObjectMapper());
        Administrador admin = new Administrador();
        admin.setNombre("Admin QA");
        admin.setEmail(EMAIL_ADMIN);
        lenient().when(usuarioRepository.findByEmail(EMAIL_ADMIN)).thenReturn(Optional.of(admin));
        lenient().when(propuestaRepo.save(any(Propuesta.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void noEditaUnaPropuestaConVotosNiGuardaCambios() {
        Propuesta existente = propuesta(12L, TipoEstado.EN_PROGRESO);
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(existente));
        when(votoRepository.existsByPropuesta_IdPropuesta(12L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.editarPropuesta(12L, propuesta(12L, TipoEstado.EN_PROGRESO), EMAIL_ADMIN))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).isEqualTo("PROPUESTA_CON_VOTOS_NO_EDITABLE");
                });
        verify(propuestaRepo, never()).save(any());
    }

    @Test
    void editaUnaPropuestaSinVotosYRegistraLaModificacion() {
        Propuesta existente = propuesta(12L, TipoEstado.EN_PROGRESO);
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(existente));
        Propuesta datos = propuesta(12L, TipoEstado.EN_PROGRESO);
        datos.setTitulo("Título revisado");

        servicio.editarPropuesta(12L, datos, EMAIL_ADMIN);

        assertThat(existente.getTitulo()).isEqualTo("Título revisado");
        verify(historialRepository).save(org.mockito.ArgumentMatchers.argThat(
                registro -> "MODIFICACION".equals(registro.getAccion())));
    }

    @Test
    void rechazaLaEdicionConTituloVacioAntesDeGuardar() {
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta(12L, TipoEstado.PENDIENTE)));
        Propuesta datos = propuesta(12L, TipoEstado.PENDIENTE);
        datos.setTitulo(" ");

        assertStatus(() -> servicio.editarPropuesta(12L, datos, EMAIL_ADMIN), HttpStatus.BAD_REQUEST);
        verify(propuestaRepo, never()).save(any());
    }

    @Test
    void informaPropuestaInexistenteAlEditar() {
        when(propuestaRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.editarPropuesta(99L, propuesta(99L, TipoEstado.PENDIENTE), EMAIL_ADMIN),
                HttpStatus.NOT_FOUND);
    }

    @Test
    void noEliminaUnaPropuestaConVotosNiSusAdjuntos() {
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta(12L, TipoEstado.EN_PROGRESO)));
        when(participacionRepository.countByPropuesta_IdPropuesta(12L)).thenReturn(2L);

        assertThatThrownBy(() -> servicio.eliminarPropuesta(12L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).isEqualTo("PROPUESTA_CON_VOTOS");
                });
        verify(propuestaRepo, never()).delete(any());
        verify(propuestaAdjuntoService, never()).eliminarDePropuesta(anyLong());
    }

    @Test
    void eliminaUnaPropuestaSinVotosJuntoConSusAdjuntos() {
        Propuesta existente = propuesta(12L, TipoEstado.PENDIENTE);
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(existente));

        assertThatCode(() -> servicio.eliminarPropuesta(12L)).doesNotThrowAnyException();

        verify(propuestaAdjuntoService).eliminarDePropuesta(12L);
        verify(propuestaRepo).delete(existente);
    }

    @Test
    void informaPropuestaYaEliminada() {
        when(propuestaRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.eliminarPropuesta(99L), HttpStatus.NOT_FOUND);
    }

    @Test
    void activarUnaPropuestaNotificaANuevosVotantes() {
        Propuesta existente = propuesta(12L, TipoEstado.PENDIENTE);
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(existente));

        servicio.cambiarEstado(12L, TipoEstado.EN_PROGRESO, EMAIL_ADMIN);

        assertThat(existente.getEstado()).isEqualTo(TipoEstado.EN_PROGRESO);
        verify(notificacionesPushService).enviarNuevaConsulta(12L, "Propuesta de prueba");
        verify(historialRepository).save(org.mockito.ArgumentMatchers.argThat(
                registro -> "CAMBIO_ESTADO".equals(registro.getAccion())));
    }

    @Test
    void cambiarAlMismoEstadoNoGuardaNiNotifica() {
        when(propuestaRepo.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta(12L, TipoEstado.EN_PROGRESO)));

        servicio.cambiarEstado(12L, TipoEstado.EN_PROGRESO, EMAIL_ADMIN);

        verify(propuestaRepo, never()).save(any());
        verify(notificacionesPushService, never()).enviarNuevaConsulta(anyLong(), any());
    }

    @Test
    void creaUnaPropuestaPendienteCuandoLaSolicitaUnCiudadano() {
        PropuestaRequestDTO solicitud = solicitud("Propuesta ciudadana", TipoEstado.EN_PROGRESO);

        servicio.crearPropuesta(solicitud, false, List.of(), EMAIL_ADMIN);

        ArgumentCaptor<Propuesta> guardada = ArgumentCaptor.forClass(Propuesta.class);
        verify(propuestaRepo).save(guardada.capture());
        assertThat(guardada.getValue().getEstado()).isEqualTo(TipoEstado.PENDIENTE);
        verify(notificacionesPushService, never()).enviarNuevaConsulta(anyLong(), any());
    }

    @Test
    void rechazaCrearUnaPropuestaSinCategoria() {
        PropuestaRequestDTO solicitud = solicitud("Sin categoría", TipoEstado.PENDIENTE);
        solicitud.setCategoria(null);

        assertStatus(() -> servicio.crearPropuesta(solicitud, true, List.of(), EMAIL_ADMIN), HttpStatus.BAD_REQUEST);
        verify(propuestaRepo, never()).save(any());
    }

    @Test
    void rechazaMasDeCincoImagenesEnUnaPropuesta() {
        PropuestaRequestDTO solicitud = solicitud("Con imágenes", TipoEstado.PENDIENTE);
        solicitud.setImagenes(List.of("/imagenes/1.png", "/imagenes/2.png", "/imagenes/3.png",
                "/imagenes/4.png", "/imagenes/5.png", "/imagenes/6.png"));

        assertStatus(() -> servicio.crearPropuesta(solicitud, true, List.of(), EMAIL_ADMIN), HttpStatus.BAD_REQUEST);
    }

    @Test
    void informaPropuestaInexistenteAlConsultarHistorial() {
        when(propuestaRepo.existsById(99L)).thenReturn(false);

        assertStatus(() -> servicio.historial(99L), HttpStatus.NOT_FOUND);
    }

    @Test
    void informaPropuestaInexistenteAlConsultarDetalle() {
        when(propuestaRepo.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.traerPropuesta(99L), HttpStatus.NOT_FOUND);
    }

    private Propuesta propuesta(Long id, TipoEstado estado) {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdPropuesta(id);
        propuesta.setTitulo("Propuesta de prueba");
        propuesta.setDescripcion("Descripción de prueba");
        propuesta.setCategoria(TipoCategoria.GENERAL);
        propuesta.setEstado(estado);
        propuesta.setImagenes(List.of());
        return propuesta;
    }

    private PropuestaRequestDTO solicitud(String titulo, TipoEstado estado) {
        PropuestaRequestDTO dto = new PropuestaRequestDTO();
        dto.setTitulo(titulo);
        dto.setDescripcion("Descripción de prueba");
        dto.setCategoria(TipoCategoria.GENERAL);
        dto.setEstado(estado);
        return dto;
    }

    private void assertStatus(Runnable accion, HttpStatus estadoEsperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(estadoEsperado));
    }
}
