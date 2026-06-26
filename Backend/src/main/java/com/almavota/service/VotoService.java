package com.almavota.service;

import com.almavota.dto.VotoResponseDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Debate;
import com.almavota.entity.Propuesta;
import com.almavota.entity.Voto;
import com.almavota.enums.TipoVoto;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.VotoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class VotoService {
    @Autowired
    private VotoRepository votoRepo;

    @Autowired
    private CiudadanoRepository ciudadanoRepository;

    @Autowired
    private PropuestaRepository propuestaRepository;

    @Autowired
    private DebateRepository debateRepository;

    public VotoResponseDTO votarPropuesta(Long idCiudadano,
                                          Long idPropuesta,
                                          TipoVoto votoEmitido) {

        Ciudadano ciudadano = ciudadanoRepository.findById(idCiudadano)
                .orElseThrow(() -> new RuntimeException("Ciudadano no encontrado"));

        Propuesta propuesta = propuestaRepository.findById(idPropuesta)
                .orElseThrow(() -> new RuntimeException("Propuesta no encontrada"));

        if (votoRepo.existsByCiudadanoAndPropuesta(ciudadano, propuesta)) {
            throw new RuntimeException("Ya votó esta propuesta");
        }

        Voto voto = Voto.builder()
                .ciudadano(ciudadano)
                .propuesta(propuesta)
                .voto(votoEmitido)
                .fechaHoraVoto(LocalDateTime.now())
                .build();

        votoRepo.save(voto);

        return generarRespuesta(voto);
    }

    public VotoResponseDTO votarDebate(Long idCiudadano,
                                       Long idDebate,
                                       TipoVoto votoEmitido) {

        Ciudadano ciudadano = ciudadanoRepository.findById(idCiudadano)
                .orElseThrow(() -> new RuntimeException("Ciudadano no encontrado"));

        Debate debate = debateRepository.findById(idDebate)
                .orElseThrow(() -> new RuntimeException("Debate no encontrado"));

        if (votoRepo.existsByCiudadanoAndDebate(ciudadano, debate)) {
            throw new RuntimeException("Ya votó este debate");
        }

        Voto voto = Voto.builder()
                .ciudadano(ciudadano)
                .debate(debate)
                .voto(votoEmitido)
                .fechaHoraVoto(LocalDateTime.now())
                .build();

        votoRepo.save(voto);

        return generarRespuesta(voto);
    }

    private VotoResponseDTO generarRespuesta(Voto voto){

        String comprobante = UUID.randomUUID()
                .toString()
                .toUpperCase()
                .substring(0,12);

        return VotoResponseDTO.builder()
                .idVoto(voto.getId_voto())
                .mensaje("Voto registrado con éxito")
                .voto(voto.getVoto())
                .fechaHoraVoto(voto.getFechaHoraVoto())
                .comprobante(comprobante)
                .build();
    }


    public List<Voto> traerVotos() {
        return votoRepo.findAll();
    }

    public Voto traerVoto(Long id) {
        return votoRepo.findById(id).orElse(null);
    }

    public void eliminarVoto(Long id) {
        votoRepo.deleteById(id);
    }
}
