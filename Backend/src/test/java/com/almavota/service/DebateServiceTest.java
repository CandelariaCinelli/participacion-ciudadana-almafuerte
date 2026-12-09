package com.almavota.service;

import com.almavota.entity.Ciudadano;
import com.almavota.entity.Administrador;
import com.almavota.entity.Debate;
import com.almavota.entity.HistorialDebate;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.HistorialDebateRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.repository.VotoDebateRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DebateServiceTest {
    private static final String EMAIL_CIUDADANO = "ciudadano@example.test";
    private static final String EMAIL_ADMIN = "admin@example.test";

    @Mock private DebateRepository debateRepo;
    @Mock private HistorialDebateRepository historialRepository;
    @Mock private ParticipacionDebateRepository participacionRepository;
    @Mock private VotoDebateRepository votoRepository;
    @Mock private UsuarioRepository usuarioRepository;

    private DebateService servicio;
    private Ciudadano ciudadano;
    private Administrador administrador;

    @BeforeEach
    void prepararServicio() {
        servicio = new DebateService(debateRepo, historialRepository, participacionRepository,
                votoRepository, usuarioRepository, new ObjectMapper());
        ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadana QA");
        ciudadano.setEmail(EMAIL_CIUDADANO);
        ciudadano.setRol(TipoRol.CIUDADANO);
        administrador = new Administrador();
        administrador.setNombre("Administrador QA");
        administrador.setEmail(EMAIL_ADMIN);
        administrador.setRol(TipoRol.ADMINISTRADOR);
        lenient().when(usuarioRepository.findByEmail(EMAIL_CIUDADANO)).thenReturn(Optional.of(ciudadano));
        lenient().when(usuarioRepository.findByEmail(EMAIL_ADMIN)).thenReturn(Optional.of(administrador));
        lenient().when(debateRepo.save(any(Debate.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void elCiudadanoCreaDebateEnPendienteYRegistraLaCreacion() {
        Debate solicitud = debate("Presupuesto participativo", TipoEstado.EN_PROGRESO);

        servicio.crearDebate(solicitud, false, EMAIL_CIUDADANO);

        ArgumentCaptor<Debate> guardado = ArgumentCaptor.forClass(Debate.class);
        verify(debateRepo).save(guardado.capture());
        assertThat(guardado.getValue().getEstado()).isEqualTo(TipoEstado.PENDIENTE);
        assertThat(guardado.getValue().getCreadoPor()).isSameAs(ciudadano);
        verify(historialRepository).save(org.mockito.ArgumentMatchers.argThat(
                registro -> "CREACION".equals(registro.getAccion())));
    }

    @Test
    void elAdministradorCreaDebateEnProgresoCuandoNoIndicaEstado() {
        Debate solicitud = debate("Consulta de barrio", null);

        servicio.crearDebate(solicitud, true, EMAIL_ADMIN);

        ArgumentCaptor<Debate> guardado = ArgumentCaptor.forClass(Debate.class);
        verify(debateRepo).save(guardado.capture());
        assertThat(guardado.getValue().getEstado()).isEqualTo(TipoEstado.EN_PROGRESO);
    }

    @Test
    void rechazaMasDeCincoImagenesConBadRequest() {
        Debate solicitud = debate("Debate con imágenes", TipoEstado.PENDIENTE);
        solicitud.setImagenes(new ArrayList<>(List.of(
                "/imagenes/1.png", "/imagenes/2.png", "/imagenes/3.png",
                "/imagenes/4.png", "/imagenes/5.png", "/imagenes/6.png")));

        assertStatus(() -> servicio.crearDebate(solicitud, false, EMAIL_CIUDADANO), HttpStatus.BAD_REQUEST);
        verify(debateRepo, never()).save(any());
    }

    @Test
    void rechazaImagenesExternasOArbitrariasConBadRequest() {
        Debate solicitud = debate("Debate con enlace externo", TipoEstado.PENDIENTE);
        solicitud.setImagenes(new ArrayList<>(List.of("https://sitio.externo.test/imagen.png")));

        assertStatus(() -> servicio.crearDebate(solicitud, false, EMAIL_CIUDADANO), HttpStatus.BAD_REQUEST);
    }

    @Test
    void rechazaCrearConUnResponsableInexistente() {
        when(usuarioRepository.findByEmail("fantasma@example.test")).thenReturn(Optional.empty());

        assertStatus(() -> servicio.crearDebate(debate("X", null), false, "fantasma@example.test"),
                HttpStatus.FORBIDDEN);
    }

    @Test
    void consultaUnDebateInexistenteSinExcepcion() {
        when(debateRepo.findById(99L)).thenReturn(Optional.empty());

        assertThat(servicio.traerDebate(99L)).isNull();
    }

    @Test
    void historialDeDebateInexistenteRespondeNotFound() {
        when(debateRepo.existsById(99L)).thenReturn(false);

        assertStatus(() -> servicio.historial(99L), HttpStatus.NOT_FOUND);
    }

    @Test
    void historialPublicoNoExponeElNombreDelCiudadano() {
        HistorialDebate registro = new HistorialDebate();
        registro.setResponsable(ciudadano);
        registro.setAccion("CREACION");
        registro.setCambiosJson("{}");
        when(debateRepo.existsById(19L)).thenReturn(true);
        when(historialRepository.findAllByDebate_IdDebateOrderByFechaHoraDesc(19L)).thenReturn(List.of(registro));

        var historial = servicio.historial(19L);

        assertThat(historial).singleElement().satisfies(entrada -> {
            assertThat(entrada.getResponsable()).isEqualTo("Ciudadanía");
            assertThat(entrada.getResponsable()).doesNotContain("Ciudadana QA");
        });
    }

    @Test
    void eliminaUnDebateSinVotosNiParticipaciones() {
        Debate debate = debate("Sin votos", TipoEstado.EN_PROGRESO);
        debate.setIdDebate(19L);
        when(debateRepo.findByIdForUpdate(19L)).thenReturn(Optional.of(debate));
        when(participacionRepository.countByDebate_IdDebate(19L)).thenReturn(0L);
        when(votoRepository.existsByDebate_IdDebate(19L)).thenReturn(false);

        assertThatCode(() -> servicio.eliminarDebate(19L)).doesNotThrowAnyException();
        verify(debateRepo).delete(debate);
    }

    @Test
    void bloqueaLaEliminacionDeUnDebateConVotos() {
        Debate debate = debate("Con votos", TipoEstado.EN_PROGRESO);
        debate.setIdDebate(19L);
        when(debateRepo.findByIdForUpdate(19L)).thenReturn(Optional.of(debate));
        when(votoRepository.existsByDebate_IdDebate(19L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.eliminarDebate(19L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).isEqualTo("DEBATE_CON_VOTOS");
                });
        verify(debateRepo, never()).delete(any());
    }

    @Test
    void informaDebateInexistenteAlEliminar() {
        when(debateRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.eliminarDebate(99L), HttpStatus.NOT_FOUND);
    }

    @Test
    void bloqueaLaEdicionDeContenidoDeUnDebateConParticipaciones() {
        Debate existente = debateExistente(19L, TipoEstado.EN_PROGRESO);
        when(debateRepo.findByIdForUpdate(19L)).thenReturn(Optional.of(existente));
        when(participacionRepository.countByDebate_IdDebate(19L)).thenReturn(1L);

        assertThatThrownBy(() -> servicio.editarDebate(
                19L, debate("Título nuevo", null), false, EMAIL_CIUDADANO))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex -> {
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getReason()).isEqualTo("DEBATE_CON_VOTOS_NO_EDITABLE");
                });
        verify(debateRepo, never()).save(any());
    }

    @Test
    void permiteAlAdministradorCambiarSoloElEstadoDeUnDebateConVotos() {
        Debate existente = debateExistente(19L, TipoEstado.EN_PROGRESO);
        when(debateRepo.findByIdForUpdate(19L)).thenReturn(Optional.of(existente));
        Debate datos = debateExistente(19L, TipoEstado.TERMINADO);

        servicio.editarDebate(19L, datos, true, EMAIL_ADMIN);

        assertThat(existente.getEstado()).isEqualTo(TipoEstado.TERMINADO);
        assertThat(existente.getTitulo()).isEqualTo("Título original");
        verify(debateRepo).save(existente);
    }

    @Test
    void ignoraElCambioDeEstadoEnviadoPorUnCiudadano() {
        Debate existente = debateExistente(19L, TipoEstado.EN_PROGRESO);
        when(debateRepo.findByIdForUpdate(19L)).thenReturn(Optional.of(existente));
        Debate datos = debateExistente(19L, TipoEstado.TERMINADO);
        datos.setTitulo("Título original");

        servicio.editarDebate(19L, datos, false, EMAIL_CIUDADANO);

        assertThat(existente.getEstado()).isEqualTo(TipoEstado.EN_PROGRESO);
    }

    @Test
    void informaDebateInexistenteAlEditar() {
        when(debateRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.editarDebate(99L, debate("X", null), false, EMAIL_CIUDADANO),
                HttpStatus.NOT_FOUND);
    }

    @ParameterizedTest
    @EnumSource(value = TipoEstado.class, names = {"EN_PROGRESO", "TERMINADO"})
    void cambiaElEstadoDeUnDebateATodosLosEstadosValidos(TipoEstado nuevoEstado) {
        Debate existente = debateExistente(19L, TipoEstado.PENDIENTE);
        when(debateRepo.findByIdForUpdate(19L)).thenReturn(Optional.of(existente));

        servicio.cambiarEstado(19L, nuevoEstado, EMAIL_ADMIN);

        assertThat(existente.getEstado()).isEqualTo(nuevoEstado);
    }

    @Test
    void cambiarEstadoAUnDebateInexistenteRespondeNotFound() {
        when(debateRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertStatus(() -> servicio.cambiarEstado(99L, TipoEstado.TERMINADO, EMAIL_ADMIN), HttpStatus.NOT_FOUND);
    }

    private Debate debate(String titulo, TipoEstado estado) {
        Debate debate = new Debate();
        debate.setTitulo(titulo);
        debate.setDescripcion("Descripción de prueba");
        debate.setEstado(estado);
        debate.setImagenes(new ArrayList<>());
        return debate;
    }

    private Debate debateExistente(Long id, TipoEstado estado) {
        Debate debate = debate("Título original", estado);
        debate.setIdDebate(id);
        return debate;
    }

    private void assertStatus(Runnable accion, HttpStatus estadoEsperado) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(estadoEsperado));
    }
}
