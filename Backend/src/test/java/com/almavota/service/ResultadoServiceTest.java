package com.almavota.service;

import com.almavota.dto.ResultadoDTO;
import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoVoto;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.VotoDebateRepository;
import com.almavota.repository.VotoPropuestaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResultadoServiceTest {
    @Mock private VotoPropuestaRepository votoPropuestaRepository;
    @Mock private VotoDebateRepository votoDebateRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private ParticipacionDebateRepository participacionDebateRepository;
    @Mock private PropuestaRepository propuestaRepository;
    @Mock private DebateRepository debateRepository;
    @InjectMocks private ResultadoService servicio;

    @Test
    void sinVotosTodosLosPorcentajesSonCeroSinDivisionPorCero() {
        darVotosPropuesta(12L, 0L, 0L);
        when(propuestaRepository.findById(12L)).thenReturn(Optional.of(propuesta(12L, "Sin votos")));

        ResultadoDTO resultado = servicio.obtenerResultadosPropuesta(12L);

        assertThat(resultado.getTotalVotos()).isZero();
        assertThat(resultado.getResultados()).allSatisfy(opcion -> {
            assertThat(opcion.getCantidadVotos()).isZero();
            assertThat(opcion.getPorcentaje()).isZero();
        });
    }

    @Test
    void calculaPorcentajesSobreElTotalDeVotos() {
        darVotosPropuesta(12L, 3L, 1L);
        when(propuestaRepository.findById(12L)).thenReturn(Optional.of(propuesta(12L, "Tres a uno")));

        ResultadoDTO resultado = servicio.obtenerResultadosPropuesta(12L);

        assertThat(resultado.getTotalVotos()).isEqualTo(4L);
        assertThat(resultado.getResultados().get(0).getVoto()).isEqualTo(TipoVoto.A_FAVOR);
        assertThat(resultado.getResultados().get(0).getPorcentaje()).isEqualTo(75.0);
        assertThat(resultado.getResultados().get(1).getPorcentaje()).isEqualTo(25.0);
    }

    @Test
    void unEmpateDaCincuentaPorCientoParaCadaOpcion() {
        darVotosPropuesta(12L, 2L, 2L);
        when(propuestaRepository.findById(12L)).thenReturn(Optional.of(propuesta(12L, "Empate")));

        ResultadoDTO resultado = servicio.obtenerResultadosPropuesta(12L);

        assertThat(resultado.getResultados()).allSatisfy(opcion ->
                assertThat(opcion.getPorcentaje()).isEqualTo(50.0));
    }

    @Test
    void conservaLaPrecisionDecimalSinRedondearPorSuCuenta() {
        darVotosPropuesta(12L, 1L, 2L);
        when(propuestaRepository.findById(12L)).thenReturn(Optional.of(propuesta(12L, "Tercios")));

        ResultadoDTO resultado = servicio.obtenerResultadosPropuesta(12L);

        assertThat(resultado.getResultados().get(0).getPorcentaje()).isCloseTo(100.0 / 3, within(0.0001));
        assertThat(resultado.getResultados().get(1).getPorcentaje()).isCloseTo(200.0 / 3, within(0.0001));
    }

    @ParameterizedTest
    @CsvSource({"0,0", "5,0", "0,5", "3,1", "2,2", "1,2", "7,4"})
    void lasCantidadesDeCadaOpcionSumanElTotal(long favor, long contra) {
        darVotosPropuesta(12L, favor, contra);
        when(propuestaRepository.findById(12L)).thenReturn(Optional.of(propuesta(12L, "Distribución")));

        ResultadoDTO resultado = servicio.obtenerResultadosPropuesta(12L);

        long sumaOpciones = resultado.getResultados().stream()
                .mapToLong(opcion -> opcion.getCantidadVotos())
                .sum();
        assertThat(sumaOpciones).isEqualTo(resultado.getTotalVotos());
        assertThat(resultado.getTotalVotos()).isEqualTo(favor + contra);
    }

    @Test
    void calculaLosResultadosDeUnDebate() {
        when(votoDebateRepository.countByDebate_IdDebateAndVoto(19L, TipoVoto.A_FAVOR)).thenReturn(1L);
        when(votoDebateRepository.countByDebate_IdDebateAndVoto(19L, TipoVoto.EN_CONTRA)).thenReturn(3L);
        Debate debate = new Debate();
        debate.setIdDebate(19L);
        debate.setTitulo("Debate de prueba");
        when(debateRepository.findById(19L)).thenReturn(Optional.of(debate));

        ResultadoDTO resultado = servicio.obtenerResultadosDebate(19L);

        assertThat(resultado.getTipoContenido()).isEqualTo(TipoContenido.DEBATE);
        assertThat(resultado.getTotalVotos()).isEqualTo(4L);
        assertThat(resultado.getResultados().get(1).getPorcentaje()).isEqualTo(75.0);
    }

    @Test
    void informaPropuestaInexistenteAlConsultarResultados() {
        when(propuestaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerResultadosPropuesta(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void informaDebateInexistenteAlConsultarResultados() {
        when(debateRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.obtenerResultadosDebate(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void consistenciaEsVerdaderaCuandoParticipacionesYVotosCoinciden() {
        when(propuestaRepository.existsById(12L)).thenReturn(true);
        when(participacionRepository.countByPropuesta_IdPropuesta(12L)).thenReturn(3L);
        darVotosPropuesta(12L, 2L, 1L);

        var consistencia = servicio.obtenerConsistenciaPropuesta(12L);

        assertThat(consistencia.isConsistente()).isTrue();
        assertThat(consistencia.getVotosAnonimos()).isEqualTo(3L);
    }

    @Test
    void consistenciaEsFalsaCuandoFaltanVotosRespectoDeLasParticipaciones() {
        when(propuestaRepository.existsById(12L)).thenReturn(true);
        when(participacionRepository.countByPropuesta_IdPropuesta(12L)).thenReturn(3L);
        darVotosPropuesta(12L, 1L, 1L);

        assertThat(servicio.obtenerConsistenciaPropuesta(12L).isConsistente()).isFalse();
    }

    @Test
    void consistenciaDeDebateCompruebaParticipacionesContraVotos() {
        when(debateRepository.existsById(19L)).thenReturn(true);
        when(participacionDebateRepository.countByDebate_IdDebate(19L)).thenReturn(2L);
        when(votoDebateRepository.countByDebate_IdDebateAndVoto(19L, TipoVoto.A_FAVOR)).thenReturn(1L);
        when(votoDebateRepository.countByDebate_IdDebateAndVoto(19L, TipoVoto.EN_CONTRA)).thenReturn(1L);

        assertThat(servicio.obtenerConsistenciaDebate(19L).isConsistente()).isTrue();
    }

    @Test
    void consistenciaDeContenidoInexistenteRespondeNotFound() {
        when(propuestaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> servicio.obtenerConsistenciaPropuesta(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private void darVotosPropuesta(Long id, long favor, long contra) {
        when(votoPropuestaRepository.countByPropuesta_IdPropuestaAndVoto(id, TipoVoto.A_FAVOR)).thenReturn(favor);
        when(votoPropuestaRepository.countByPropuesta_IdPropuestaAndVoto(id, TipoVoto.EN_CONTRA)).thenReturn(contra);
    }

    private Propuesta propuesta(Long id, String titulo) {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdPropuesta(id);
        propuesta.setTitulo(titulo);
        return propuesta;
    }
}
