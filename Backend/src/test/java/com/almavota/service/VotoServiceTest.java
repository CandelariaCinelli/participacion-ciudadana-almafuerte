package com.almavota.service;

import com.almavota.entity.Ciudadano;
import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.entity.Participacion;
import com.almavota.entity.ParticipacionDebate;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoVoto;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.VotoDebateRepository;
import com.almavota.repository.VotoPropuestaRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VotoServiceTest {
    @Mock private VotoDebateRepository votoDebateRepository;
    @Mock private ParticipacionDebateRepository participacionDebateRepository;
    @Mock private VotoPropuestaRepository votoPropuestaRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private CiudadanoRepository ciudadanoRepository;
    @Mock private PropuestaRepository propuestaRepository;
    @Mock private DebateRepository debateRepository;
    @InjectMocks private VotoService servicio;

    private Ciudadano ciudadano;

    @BeforeEach
    void prepararCiudadano() {
        ciudadano = new Ciudadano();
        ciudadano.setIdUsuario(7L);
        ciudadano.setNombre("Ciudadana QA");
        ciudadano.setEstadoVerificacion(EstadoVerificacion.VERIFICADO);
    }

    @Test
    void registraVotoValidoEnPropuestaActiva() {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdPropuesta(12L);
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(propuestaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta));
        when(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(7L, 12L)).thenReturn(false);

        var respuesta = servicio.votarPropuesta(7L, 12L, TipoVoto.A_FAVOR);

        assertThat(respuesta.getMensaje()).contains("participación");
        verify(participacionRepository).saveAndFlush(any(Participacion.class));
        verify(votoPropuestaRepository).saveAndFlush(argThat(voto ->
                voto.getPropuesta() == propuesta && voto.getVoto() == TipoVoto.A_FAVOR));
    }

    @Test
    void rechazaVotoDuplicadoEnPropuestaConConflicto() {
        Propuesta propuesta = new Propuesta();
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(propuestaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta));
        when(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(7L, 12L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.votarPropuesta(7L, 12L, TipoVoto.EN_CONTRA))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(participacionRepository, never()).saveAndFlush(any());
    }

    @Test
    void rechazaVotoEnDebateFueraDeProgreso() {
        Debate debate = new Debate();
        debate.setEstado(TipoEstado.TERMINADO);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(debateRepository.findByIdForUpdate(19L)).thenReturn(Optional.of(debate));

        assertThatThrownBy(() -> servicio.votarDebate(7L, 19L, TipoVoto.A_FAVOR))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.LOCKED);
        verify(participacionDebateRepository, never()).saveAndFlush(any());
        verify(votoDebateRepository, never()).saveAndFlush(any());
    }

    @Test
    void registraVotoDeDebateSeparandoParticipacionYOpcion() {
        Debate debate = new Debate();
        debate.setIdDebate(19L);
        debate.setEstado(TipoEstado.EN_PROGRESO);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(debateRepository.findByIdForUpdate(19L)).thenReturn(Optional.of(debate));
        when(participacionDebateRepository.existsByCiudadano_IdUsuarioAndDebate_IdDebate(7L, 19L)).thenReturn(false);

        servicio.votarDebate(7L, 19L, TipoVoto.EN_CONTRA);

        verify(participacionDebateRepository).saveAndFlush(any(ParticipacionDebate.class));
        verify(votoDebateRepository).saveAndFlush(argThat(voto ->
                voto.getDebate() == debate && voto.getVoto() == TipoVoto.EN_CONTRA));
    }

    @Test
    void rechazaVotoDuplicadoEnDebateConConflicto() {
        Debate debate = new Debate();
        debate.setEstado(TipoEstado.EN_PROGRESO);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(debateRepository.findByIdForUpdate(19L)).thenReturn(Optional.of(debate));
        when(participacionDebateRepository.existsByCiudadano_IdUsuarioAndDebate_IdDebate(7L, 19L)).thenReturn(true);

        assertThatThrownBy(() -> servicio.votarDebate(7L, 19L, TipoVoto.A_FAVOR))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(votoDebateRepository, never()).saveAndFlush(any());
    }

    @Test
    void convierteSoloLaViolacionDelIndiceUnicoDePropuestaEn409() {
        Propuesta propuesta = new Propuesta();
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(propuestaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta));
        when(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(7L, 12L)).thenReturn(false);
        when(participacionRepository.saveAndFlush(any(Participacion.class))).thenThrow(
                violacionIntegridad("uq_participacion_ciudadano_propuesta", "23505")
        );

        assertThatThrownBy(() -> servicio.votarPropuesta(7L, 12L, TipoVoto.A_FAVOR))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void noConvierteOtrasViolacionesDeIntegridadEn409() {
        Propuesta propuesta = new Propuesta();
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        DataIntegrityViolationException error = violacionIntegridad(
                "uq_participacion_ciudadano_propuesta",
                "23503"
        );
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(propuestaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta));
        when(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(7L, 12L)).thenReturn(false);
        when(participacionRepository.saveAndFlush(any(Participacion.class))).thenThrow(error);

        assertThatThrownBy(() -> servicio.votarPropuesta(7L, 12L, TipoVoto.A_FAVOR))
                .isSameAs(error);
    }

    @Test
    void noConvierteUnIndiceUnicoDistintoEn409() {
        Propuesta propuesta = new Propuesta();
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        DataIntegrityViolationException error = violacionIntegridad("uq_otro_indice", "23505");
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(propuestaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta));
        when(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(7L, 12L)).thenReturn(false);
        when(participacionRepository.saveAndFlush(any(Participacion.class))).thenThrow(error);

        assertThatThrownBy(() -> servicio.votarPropuesta(7L, 12L, TipoVoto.A_FAVOR))
                .isSameAs(error);
    }

    @Test
    void rechazaEliminarUnVotoParaConservarSuInmutabilidad() {
        assertThatThrownBy(() -> servicio.eliminarVoto(21L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        verify(votoDebateRepository, never()).deleteById(any());
        verify(votoPropuestaRepository, never()).deleteById(any());
    }

    @Test
    void votarPorCorreoResuelveAlCiudadanoAutenticadoYRegistraElVoto() {
        Propuesta propuesta = new Propuesta();
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        when(ciudadanoRepository.findByEmail("ciudadana@example.test")).thenReturn(Optional.of(ciudadano));
        when(ciudadanoRepository.findById(7L)).thenReturn(Optional.of(ciudadano));
        when(propuestaRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(propuesta));
        when(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(7L, 12L)).thenReturn(false);

        servicio.votarPropuestaPorCorreo("ciudadana@example.test", 12L, TipoVoto.A_FAVOR);

        verify(votoPropuestaRepository).saveAndFlush(any());
    }

    @Test
    void votarPorCorreoDeUnaCuentaInexistenteRespondeForbiddenSinRegistrarNada() {
        when(ciudadanoRepository.findByEmail("fantasma@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.votarDebatePorCorreo("fantasma@example.test", 19L, TipoVoto.A_FAVOR))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(participacionDebateRepository, never()).saveAndFlush(any());
        verify(votoDebateRepository, never()).saveAndFlush(any());
    }

    private DataIntegrityViolationException violacionIntegridad(String indice, String sqlState) {
        SQLException excepcionSql = new SQLException("constraint violation", sqlState);
        ConstraintViolationException violacion = new ConstraintViolationException(
                "constraint violation",
                excepcionSql,
                indice
        );
        return new DataIntegrityViolationException("database integrity violation", violacion);
    }
}
