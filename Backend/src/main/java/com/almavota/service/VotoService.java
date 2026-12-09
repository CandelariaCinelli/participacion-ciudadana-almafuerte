package com.almavota.service;

import com.almavota.dto.VotoResponseDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Debate;
import com.almavota.entity.Participacion;
import com.almavota.entity.ParticipacionDebate;
import com.almavota.entity.Propuesta;
import com.almavota.entity.VotoDebate;
import com.almavota.entity.VotoPropuesta;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VotoService {
    private static final String INDICE_PARTICIPACION_PROPUESTA = "uq_participacion_ciudadano_propuesta";
    private static final String INDICE_PARTICIPACION_DEBATE = "uq_participacion_ciudadano_debate";

    private final VotoDebateRepository votoDebateRepository;
    private final ParticipacionDebateRepository participacionDebateRepository;
    private final VotoPropuestaRepository votoPropuestaRepository;
    private final ParticipacionRepository participacionRepository;
    private final CiudadanoRepository ciudadanoRepository;
    private final PropuestaRepository propuestaRepository;
    private final DebateRepository debateRepository;

    public VotoService(
            VotoDebateRepository votoDebateRepository,
            ParticipacionDebateRepository participacionDebateRepository,
            VotoPropuestaRepository votoPropuestaRepository,
            ParticipacionRepository participacionRepository,
            CiudadanoRepository ciudadanoRepository,
            PropuestaRepository propuestaRepository,
            DebateRepository debateRepository
    ) {
        this.votoDebateRepository = votoDebateRepository;
        this.participacionDebateRepository = participacionDebateRepository;
        this.votoPropuestaRepository = votoPropuestaRepository;
        this.participacionRepository = participacionRepository;
        this.ciudadanoRepository = ciudadanoRepository;
        this.propuestaRepository = propuestaRepository;
        this.debateRepository = debateRepository;
    }

    @Transactional
    public VotoResponseDTO votarPropuestaPorCorreo(String emailCiudadano,
                                                   Long idPropuesta,
                                                   TipoVoto votoEmitido) {
        return votarPropuesta(idCiudadanoPorCorreo(emailCiudadano), idPropuesta, votoEmitido);
    }

    @Transactional
    public VotoResponseDTO votarDebatePorCorreo(String emailCiudadano,
                                                Long idDebate,
                                                TipoVoto votoEmitido) {
        return votarDebate(idCiudadanoPorCorreo(emailCiudadano), idDebate, votoEmitido);
    }

    private Long idCiudadanoPorCorreo(String emailCiudadano) {
        return ciudadanoRepository.findByEmail(emailCiudadano)
                .map(Ciudadano::getIdUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    @Transactional
    public VotoResponseDTO votarPropuesta(Long idCiudadano,
                                          Long idPropuesta,
                                          TipoVoto votoEmitido) {
        validarOpcion(votoEmitido);
        Ciudadano ciudadano = ciudadanoRepository.findById(idCiudadano)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));

        if (ciudadano.getEstadoVerificacion() != EstadoVerificacion.VERIFICADO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "CIUDADANO_NO_VERIFICADO");
        }

        Propuesta propuesta = propuestaRepository.findByIdForUpdate(idPropuesta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (propuesta.getEstado() != TipoEstado.EN_PROGRESO) {
            throw new ResponseStatusException(HttpStatus.LOCKED);
        }

        if (participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(
                idCiudadano, idPropuesta)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "VOTO_DUPLICADO");
        }

        Participacion participacion = new Participacion();
        participacion.setCiudadano(ciudadano);
        participacion.setPropuesta(propuesta);
        try {
            participacionRepository.saveAndFlush(participacion);
        } catch (DataIntegrityViolationException error) {
            if (esViolacionUnicaEsperada(error, INDICE_PARTICIPACION_PROPUESTA)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "VOTO_DUPLICADO", error);
            }
            throw error;
        }

        VotoPropuesta voto = new VotoPropuesta();
        voto.setPropuesta(propuesta);
        voto.setVoto(votoEmitido);
        votoPropuestaRepository.saveAndFlush(voto);

        return respuestaDeVoto();
    }

    @Transactional
    public VotoResponseDTO votarDebate(Long idCiudadano,
                                       Long idDebate,
                                       TipoVoto votoEmitido) {
        validarOpcion(votoEmitido);

        Ciudadano ciudadano = ciudadanoRepository.findById(idCiudadano)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        if (ciudadano.getEstadoVerificacion() != EstadoVerificacion.VERIFICADO) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "CIUDADANO_NO_VERIFICADO");
        }

        Debate debate = debateRepository.findByIdForUpdate(idDebate)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (debate.getEstado() != TipoEstado.EN_PROGRESO) {
            throw new ResponseStatusException(HttpStatus.LOCKED);
        }

        if (participacionDebateRepository.existsByCiudadano_IdUsuarioAndDebate_IdDebate(
                idCiudadano, idDebate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "VOTO_DUPLICADO");
        }

        ParticipacionDebate participacion = new ParticipacionDebate();
        participacion.setCiudadano(ciudadano);
        participacion.setDebate(debate);
        try {
            participacionDebateRepository.saveAndFlush(participacion);
        } catch (DataIntegrityViolationException error) {
            if (esViolacionUnicaEsperada(error, INDICE_PARTICIPACION_DEBATE)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "VOTO_DUPLICADO", error);
            }
            throw error;
        }

        VotoDebate voto = new VotoDebate();
        voto.setDebate(debate);
        voto.setVoto(votoEmitido);
        votoDebateRepository.saveAndFlush(voto);

        return respuestaDeVoto();
    }

    private boolean esViolacionUnicaEsperada(Throwable error, String indiceUnicoEsperado) {
        Throwable causa = error;
        while (causa != null && causa.getCause() != causa) {
            if (causa instanceof ConstraintViolationException violacion) {
                SQLException excepcionSql = violacion.getSQLException();
                return excepcionSql != null
                        && "23505".equals(excepcionSql.getSQLState())
                        && indiceUnicoEsperado.equals(violacion.getConstraintName());
            }
            causa = causa.getCause();
        }
        return false;
    }

    private VotoResponseDTO respuestaDeVoto() {
        return VotoResponseDTO.builder()
                .mensaje("Tu participación fue registrada.")
                .build();
    }

    private void validarOpcion(TipoVoto voto) {
        if (voto == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccioná una opción válida.");
        }
    }

    public void eliminarVoto(Long id) {
        throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED, "VOTOS_INMUTABLES");
    }
}
