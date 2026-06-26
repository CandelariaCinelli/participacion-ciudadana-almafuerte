package com.almavota.service;

import com.almavota.dto.ResultadoAuditorDTO;
import com.almavota.dto.ResultadoDTO;
import com.almavota.dto.ResultadoVotacionDTO;
import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoVoto;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.VotoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ResultadoService {
    @Autowired
    private VotoRepository votoRepository;

    @Autowired
    private PropuestaRepository propuestaRepository;

    @Autowired
    private DebateRepository debateRepository;

    public ResultadoDTO obtenerResultadosPropuesta(Long idPropuesta) {

        Propuesta propuesta =
                propuestaRepository.findById(idPropuesta)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Propuesta no encontrada"));

        return construirResultado(
                idPropuesta,
                TipoContenido.PROPUESTA,
                propuesta.getTitulo(),
                votoRepository.countByPropuesta_IdPropuestaAndVoto(
                        idPropuesta,
                        TipoVoto.A_FAVOR),
                votoRepository.countByPropuesta_IdPropuestaAndVoto(
                        idPropuesta,
                        TipoVoto.EN_CONTRA)
        );
    }

    public ResultadoDTO obtenerResultadosDebate(
            Long idDebate) {

        Debate debate =
                debateRepository.findById(idDebate)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Debate no encontrado"));

        return construirResultado(
                idDebate,
                TipoContenido.DEBATE,
                debate.getTitulo(),
                votoRepository.countByDebate_idDebateAndVoto(
                        idDebate,
                        TipoVoto.A_FAVOR),
                votoRepository.countByDebate_idDebateAndVoto(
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
    public List<ResultadoAuditorDTO> obtenerAuditorPropuesta(Long idPropuesta){

        return votoRepository.findByPropuesta_idPropuesta(idPropuesta)
                .stream()
                .map(voto ->
                        new ResultadoAuditorDTO(
                                voto.getId_voto(),
                                idPropuesta,
                                TipoContenido.PROPUESTA,
                                voto.getVoto(),
                                voto.getFechaHoraVoto()
                        ))
                .toList();
    }
    public List<ResultadoAuditorDTO> obtenerAuditorDebate(Long idDebate){

        return votoRepository.findByDebate_idDebate(idDebate)
                .stream()
                .map(voto ->
                        new ResultadoAuditorDTO(
                                voto.getId_voto(),
                                idDebate,
                                TipoContenido.DEBATE,
                                voto.getVoto(),
                                voto.getFechaHoraVoto()
                        ))
                .toList();
    }
}
