package com.almavota.service;

import com.almavota.entity.Ciudadano;
import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoVoto;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.VotoDebateRepository;
import com.almavota.repository.VotoPropuestaRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Ramas de negocio de VotoService no cubiertas por VotoServiceTest. */
@ExtendWith(MockitoExtension.class)
class VotoServiceRamasTest {

    private static final String EMAIL = "ciudadana@example.test";

    @Mock private VotoDebateRepository votoDebateRepository;
    @Mock private ParticipacionDebateRepository participacionDebateRepository;
    @Mock private VotoPropuestaRepository votoPropuestaRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private CiudadanoRepository ciudadanoRepository;
    @Mock private PropuestaRepository propuestaRepository;
    @Mock private DebateRepository debateRepository;

    private VotoService servicio;

    @BeforeEach
    void crearServicio() {
        servicio = new VotoService(
                votoDebateRepository, participacionDebateRepository, votoPropuestaRepository,
                participacionRepository, ciudadanoRepository, propuestaRepository, debateRepository);
    }

    @Test
    void votoPropuestaPorCorreoDesconocidoDevuelve403() {
        when(ciudadanoRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertEstado(() -> servicio.votarPropuestaPorCorreo(EMAIL, 1L, TipoVoto.A_FAVOR), HttpStatus.FORBIDDEN);
        verify(votoPropuestaRepository, never()).saveAndFlush(any());
    }

    @Test
    void votoDebatePorCorreoDesconocidoDevuelve403() {
        when(ciudadanoRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertEstado(() -> servicio.votarDebatePorCorreo(EMAIL, 1L, TipoVoto.EN_CONTRA), HttpStatus.FORBIDDEN);
        verify(votoDebateRepository, never()).saveAndFlush(any());
    }

    @Test
    void votoPropuestaDeCiudadanoInexistenteDevuelve403() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.empty());

        assertEstado(() -> servicio.votarPropuesta(1L, 2L, TipoVoto.A_FAVOR), HttpStatus.FORBIDDEN);
    }

    @Test
    void votoPropuestaInexistenteDevuelve404SinRegistrarParticipacion() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.VERIFICADO)));
        when(propuestaRepository.findByIdForUpdate(2L)).thenReturn(Optional.empty());

        assertEstado(() -> servicio.votarPropuesta(1L, 2L, TipoVoto.A_FAVOR), HttpStatus.NOT_FOUND);
        verify(participacionRepository, never()).saveAndFlush(any());
    }

    @Test
    void votoDebateDeCiudadanoNoVerificadoDevuelve403() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.RECHAZADO)));

        assertThatThrownBy(() -> servicio.votarDebate(1L, 2L, TipoVoto.A_FAVOR))
                .isInstanceOfSatisfying(ResponseStatusException.class, error -> {
                    assertThat(error.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(error.getReason()).isEqualTo("CIUDADANO_NO_VERIFICADO");
                });
        verify(participacionDebateRepository, never()).saveAndFlush(any());
    }

    @Test
    void votoDebateInexistenteDevuelve404() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.VERIFICADO)));
        when(debateRepository.findByIdForUpdate(2L)).thenReturn(Optional.empty());

        assertEstado(() -> servicio.votarDebate(1L, 2L, TipoVoto.A_FAVOR), HttpStatus.NOT_FOUND);
    }

    @Test
    void votoEnDebateCerradoDevuelve423() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.VERIFICADO)));
        when(debateRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(debate(TipoEstado.TERMINADO)));

        assertEstado(() -> servicio.votarDebate(1L, 2L, TipoVoto.A_FAVOR), HttpStatus.LOCKED);
        verify(participacionDebateRepository, never()).saveAndFlush(any());
    }

    @Test
    void votoDebateDuplicadoPorConsultaPrevia409() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.VERIFICADO)));
        when(debateRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(debate(TipoEstado.EN_PROGRESO)));
        when(participacionDebateRepository.existsByCiudadano_IdUsuarioAndDebate_IdDebate(1L, 2L)).thenReturn(true);

        assertEstado(() -> servicio.votarDebate(1L, 2L, TipoVoto.A_FAVOR), HttpStatus.CONFLICT);
        verify(votoDebateRepository, never()).saveAndFlush(any());
    }

    @Test
    void violacionDeUnicidadEsperadaEnDebateSeTraduceA409() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.VERIFICADO)));
        when(debateRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(debate(TipoEstado.EN_PROGRESO)));
        when(participacionDebateRepository.saveAndFlush(any())).thenThrow(
                new DataIntegrityViolationException("duplicado", violacion("uq_participacion_ciudadano_debate")));

        assertEstado(() -> servicio.votarDebate(1L, 2L, TipoVoto.A_FAVOR), HttpStatus.CONFLICT);
    }

    @Test
    void otraViolacionDeIntegridadSePropagaSinDisfrazarlaComoDuplicado() {
        when(ciudadanoRepository.findById(1L)).thenReturn(Optional.of(ciudadano(EstadoVerificacion.VERIFICADO)));
        when(propuestaRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(propuesta(TipoEstado.EN_PROGRESO)));
        when(participacionRepository.saveAndFlush(any())).thenThrow(
                new DataIntegrityViolationException("otra restriccion", violacion("participacion_id_propuesta_fkey")));

        assertThatThrownBy(() -> servicio.votarPropuesta(1L, 2L, TipoVoto.A_FAVOR))
                .isInstanceOf(DataIntegrityViolationException.class);
        verify(votoPropuestaRepository, never()).saveAndFlush(any());
    }

    private static void assertEstado(Runnable operacion, HttpStatus esperado) {
        assertThatThrownBy(operacion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(esperado));
    }

    private static ConstraintViolationException violacion(String indice) {
        return new ConstraintViolationException("violacion", new SQLException("violacion", "23505"), indice);
    }

    private static Ciudadano ciudadano(EstadoVerificacion estado) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setIdUsuario(1L);
        ciudadano.setEmail(EMAIL);
        ciudadano.setEstadoVerificacion(estado);
        return ciudadano;
    }

    private static Propuesta propuesta(TipoEstado estado) {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdPropuesta(2L);
        propuesta.setEstado(estado);
        return propuesta;
    }

    private static Debate debate(TipoEstado estado) {
        Debate debate = new Debate();
        debate.setIdDebate(2L);
        debate.setEstado(estado);
        return debate;
    }
}
