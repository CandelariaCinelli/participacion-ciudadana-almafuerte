package com.almavota.service;

import com.almavota.dto.ResultadoDTO;
import com.almavota.dto.ResultadoVotacionDTO;
import com.almavota.dto.ConsistenciaVotacionDTO;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ResultadoService {
    private final VotoDebateRepository votoDebateRepository;
    private final ParticipacionDebateRepository participacionDebateRepository;
    private final VotoPropuestaRepository votoPropuestaRepository;
    private final ParticipacionRepository participacionRepository;
    private final PropuestaRepository propuestaRepository;
    private final DebateRepository debateRepository;

    public ResultadoService(
            VotoDebateRepository votoDebateRepository,
            ParticipacionDebateRepository participacionDebateRepository,
            VotoPropuestaRepository votoPropuestaRepository,
            ParticipacionRepository participacionRepository,
            PropuestaRepository propuestaRepository,
            DebateRepository debateRepository
    ) {
        this.votoDebateRepository = votoDebateRepository;
        this.participacionDebateRepository = participacionDebateRepository;
        this.votoPropuestaRepository = votoPropuestaRepository;
        this.participacionRepository = participacionRepository;
        this.propuestaRepository = propuestaRepository;
        this.debateRepository = debateRepository;
    }

    public ResultadoDTO obtenerResultadosPropuesta(Long idPropuesta) {

        Propuesta propuesta =
                propuestaRepository.findById(idPropuesta)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Propuesta no encontrada."));

        return construirResultado(
                idPropuesta,
                TipoContenido.PROPUESTA,
                propuesta.getTitulo(),
                votoPropuestaRepository.countByPropuesta_IdPropuestaAndVoto(
                        idPropuesta,
                        TipoVoto.A_FAVOR),
                votoPropuestaRepository.countByPropuesta_IdPropuestaAndVoto(
                        idPropuesta,
                        TipoVoto.EN_CONTRA)
        );
    }

    public ResultadoDTO obtenerResultadosDebate(
            Long idDebate) {

        Debate debate =
                debateRepository.findById(idDebate)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Debate no encontrado."));

        return construirResultado(
                idDebate,
                TipoContenido.DEBATE,
                debate.getTitulo(),
                votoDebateRepository.countByDebate_IdDebateAndVoto(
                        idDebate,
                        TipoVoto.A_FAVOR),
                votoDebateRepository.countByDebate_IdDebateAndVoto(
                        idDebate,
                        TipoVoto.EN_CONTRA)
        );
    }

    private ResultadoDTO construirResultado(
            Long idContenido,
            TipoContenido tipoContenido,
            String titulo,
            Long votosFavor,
            Long votosContra) {

        Long total = votosFavor + votosContra;

        Double porcentajeFavor =
                total == 0 ? 0 :
                        (votosFavor * 100.0) / total;

        Double porcentajeContra =
                total == 0 ? 0 :
                        (votosContra * 100.0) / total;

        ResultadoVotacionDTO favor =
                new ResultadoVotacionDTO(
                        TipoVoto.A_FAVOR,
                        votosFavor,
                        porcentajeFavor);

        ResultadoVotacionDTO contra =
                new ResultadoVotacionDTO(
                        TipoVoto.EN_CONTRA,
                        votosContra,
                        porcentajeContra);

        return new ResultadoDTO(
                idContenido,
                tipoContenido,
                titulo,
                total,
                List.of(favor, contra)
        );
    }
    public ResultadoDTO obtenerAuditorPropuesta(Long idPropuesta) {
        return obtenerResultadosPropuesta(idPropuesta);
    }

    public ResultadoDTO obtenerAuditorDebate(Long idDebate) {
        return obtenerResultadosDebate(idDebate);
    }

    public long obtenerParticipacionesPropuesta(Long idPropuesta) {
        return participacionRepository.countByPropuesta_IdPropuesta(idPropuesta);
    }

    public ConsistenciaVotacionDTO obtenerConsistenciaPropuesta(Long idPropuesta) {
        if (!propuestaRepository.existsById(idPropuesta)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Propuesta no encontrada.");
        }
        long participaciones = participacionRepository.countByPropuesta_IdPropuesta(idPropuesta);
        long votos = votoPropuestaRepository.countByPropuesta_IdPropuestaAndVoto(idPropuesta, TipoVoto.A_FAVOR)
                + votoPropuestaRepository.countByPropuesta_IdPropuestaAndVoto(idPropuesta, TipoVoto.EN_CONTRA);
        return new ConsistenciaVotacionDTO(participaciones, votos, participaciones == votos);
    }

    public ConsistenciaVotacionDTO obtenerConsistenciaDebate(Long idDebate) {
        if (!debateRepository.existsById(idDebate)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Debate no encontrado.");
        }
        long participaciones = participacionDebateRepository.countByDebate_IdDebate(idDebate);
        long votos = votoDebateRepository.countByDebate_IdDebateAndVoto(idDebate, TipoVoto.A_FAVOR)
                + votoDebateRepository.countByDebate_IdDebateAndVoto(idDebate, TipoVoto.EN_CONTRA);
        return new ConsistenciaVotacionDTO(participaciones, votos, participaciones == votos);
    }
}
