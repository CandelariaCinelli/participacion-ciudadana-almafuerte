package com.almavota.service;

import com.almavota.dto.ComentarioRequestDTO;
import com.almavota.dto.ComentarioResponseDTO;
import com.almavota.entity.Comentario;
import com.almavota.entity.Ciudadano;
import com.almavota.enums.TipoContenido;
import com.almavota.repository.ComentarioRepository;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.List;
import java.util.Objects;

@Service
public class ComentarioService {
    private final ComentarioRepository comentarioRepo;
    private final CiudadanoRepository ciudadanoRepository;
    private final PropuestaRepository propuestaRepository;
    private final DebateRepository debateRepository;

    public ComentarioService(
            ComentarioRepository comentarioRepo,
            CiudadanoRepository ciudadanoRepository,
            PropuestaRepository propuestaRepository,
            DebateRepository debateRepository
    ) {
        this.comentarioRepo = comentarioRepo;
        this.ciudadanoRepository = ciudadanoRepository;
        this.propuestaRepository = propuestaRepository;
        this.debateRepository = debateRepository;
    }

    /** Devuelve únicamente los comentarios asociados a la propuesta o debate solicitado. */
    @Transactional(readOnly = true)
    public List<ComentarioResponseDTO> listarPorContenido(TipoContenido tipo, Long idContenido) {
        if (idContenido == null || idContenido <= 0 || tipo == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccioná una propuesta o un debate válido.");
        }
        return comentarioRepo.findAllByTipoContenidoAndIdContenidoOrderByFechaDesc(tipo, idContenido)
                .stream()
                .map(this::aResponse)
                .toList();
    }

    /** Guarda el comentario vinculándolo al ciudadano autenticado y al contenido indicado. */
    public void crearParaContenido(ComentarioRequestDTO solicitud, String emailCiudadano) {
        Comentario comentario = new Comentario();
        comentario.setContenido(solicitud.getContenido());
        comentario.setTipoContenido(solicitud.getTipoContenido());
        comentario.setIdContenido(solicitud.getIdContenido());
        crearComentario(comentario, emailCiudadano);
    }

    /** Conserva los endpoints heredados sin exponer email ni documento de los autores. */
    @Transactional(readOnly = true)
    public List<ComentarioResponseDTO> traerComentarios() {
        return comentarioRepo.findAll().stream().map(this::aResponse).toList();
    }

    @Transactional(readOnly = true)
    public ComentarioResponseDTO traerComentario(Long id) {
        return comentarioRepo.findById(id).map(this::aResponse).orElse(null);
    }

    private ComentarioResponseDTO aResponse(Comentario comentario) {
        return new ComentarioResponseDTO(
                comentario.getId_comentario(),
                comentario.getContenido(),
                comentario.getCiudadano() == null ? "Ciudadano" : comentario.getCiudadano().getNombre(),
                comentario.getFecha(),
                comentario.getTipoContenido(),
                comentario.getIdContenido()
        );
    }

    public void crearComentario(Comentario solicitud, String emailCiudadano) {
        validarComentario(solicitud.getContenido(), solicitud.getTipoContenido(), solicitud.getIdContenido());
        Ciudadano ciudadano = ciudadanoRepository.findByEmail(emailCiudadano)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Solo una cuenta ciudadana puede comentar."
                ));

        Comentario comentario = new Comentario();
        comentario.setContenido(solicitud.getContenido().trim());
        comentario.setFecha(new Date());
        comentario.setTipoContenido(solicitud.getTipoContenido());
        comentario.setIdContenido(solicitud.getIdContenido());
        comentario.setCiudadano(ciudadano);
        comentarioRepo.save(comentario);
    }

    /** Transaccional: la verificación de autoría lee el autor perezoso fuera de la sesión de la petición. */
    @Transactional
    public void eliminarComentario(Long id, String email, boolean administrador) {
        Comentario comentario = buscarComentario(id);
        verificarPermiso(comentario, email, administrador);
        comentarioRepo.delete(comentario);
    }

    @Transactional
    public void editarComentario(Long id, String contenido, String email, boolean administrador) {
        Comentario comentario = buscarComentario(id);
        verificarPermiso(comentario, email, administrador);
        validarContenido(contenido);
        comentario.setContenido(contenido.trim());
        comentarioRepo.save(comentario);
    }

    private Comentario buscarComentario(Long id) {
        return comentarioRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No se encontró el comentario solicitado."
                ));
    }

    private void verificarPermiso(Comentario comentario, String email, boolean administrador) {
        if (administrador) return;
        if (comentario.getCiudadano() == null
                || !Objects.equals(comentario.getCiudadano().getEmail(), email)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tenés permiso para modificar este comentario."
            );
        }
    }

    private void validarComentario(String contenido, TipoContenido tipo, Long idContenido) {
        validarContenido(contenido);
        if (tipo == null || idContenido == null || idContenido <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccioná una propuesta o un debate válido.");
        }
        boolean contenidoExiste = tipo == TipoContenido.PROPUESTA
                ? propuestaRepository.existsById(idContenido)
                : debateRepository.existsById(idContenido);
        if (!contenidoExiste) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La iniciativa ya no está disponible.");
        }
    }

    private void validarContenido(String contenido) {
        if (contenido == null || contenido.isBlank() || contenido.length() > 2000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El comentario debe tener entre 1 y 2000 caracteres."
            );
        }
    }
}
