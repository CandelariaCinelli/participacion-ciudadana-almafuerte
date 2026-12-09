package com.almavota.service;

import com.almavota.dto.ParticipacionDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.enums.TipoContenido;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service
public class ParticipacionService {
    private final CiudadanoRepository ciudadanoRepository;
    private final ParticipacionRepository participacionRepository;
    private final ParticipacionDebateRepository participacionDebateRepository;

    public ParticipacionService(
            CiudadanoRepository ciudadanoRepository,
            ParticipacionRepository participacionRepository,
            ParticipacionDebateRepository participacionDebateRepository
    ) {
        this.ciudadanoRepository = ciudadanoRepository;
        this.participacionRepository = participacionRepository;
        this.participacionDebateRepository = participacionDebateRepository;
    }

    /** Lista las participaciones del ciudadano autenticado en propuestas y debates, sin la opción elegida. */
    @Transactional(readOnly = true)
    public List<ParticipacionDTO> mias(String email) {
        Ciudadano ciudadano = ciudadanoRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        Long idCiudadano = ciudadano.getIdUsuario();
        Stream<ParticipacionDTO> propuestas = participacionRepository
                .findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(idCiudadano)
                .stream()
                .map(participacion -> new ParticipacionDTO(
                        TipoContenido.PROPUESTA,
                        participacion.getPropuesta().getIdPropuesta(),
                        participacion.getPropuesta().getTitulo(),
                        participacion.getPropuesta().getCategoria(),
                        participacion.getFechaParticipacion(),
                        participacion.getPropuesta().getEstado()
                ));
        Stream<ParticipacionDTO> debates = participacionDebateRepository
                .findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(idCiudadano)
                .stream()
                .map(participacion -> new ParticipacionDTO(
                        TipoContenido.DEBATE,
                        participacion.getDebate().getIdDebate(),
                        participacion.getDebate().getTitulo(),
                        null,
                        participacion.getFechaParticipacion(),
                        participacion.getDebate().getEstado()
                ));
        return Stream.concat(propuestas, debates)
                .sorted(Comparator.comparing(ParticipacionDTO::getFechaParticipacion).reversed())
                .toList();
    }
}
