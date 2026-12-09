package com.almavota.service;

import com.almavota.dto.DebateResponseDTO;
import com.almavota.dto.HistorialPropuestaDTO;
import com.almavota.entity.Debate;
import com.almavota.entity.HistorialDebate;
import com.almavota.entity.Usuario;
import com.almavota.enums.TipoEstado;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.HistorialDebateRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.repository.VotoDebateRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class DebateService {
    private final DebateRepository debateRepo;
    private final HistorialDebateRepository historialRepository;
    private final ParticipacionDebateRepository participacionRepository;
    private final VotoDebateRepository votoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public DebateService(
            DebateRepository debateRepo,
            HistorialDebateRepository historialRepository,
            ParticipacionDebateRepository participacionRepository,
            VotoDebateRepository votoRepository,
            UsuarioRepository usuarioRepository,
            ObjectMapper objectMapper
    ) {
        this.debateRepo = debateRepo;
        this.historialRepository = historialRepository;
        this.participacionRepository = participacionRepository;
        this.votoRepository = votoRepository;
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<DebateResponseDTO> traerDebates() {
        return debateRepo.findAll().stream().map(this::aResponse).toList();
    }

    @Transactional(readOnly = true)
    public DebateResponseDTO traerDebate(Long id) {
        return debateRepo.findById(id).map(this::aResponse).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<HistorialPropuestaDTO> historial(Long id) {
        if (!debateRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El debate no existe.");
        }
        return historialRepository.findAllByDebate_IdDebateOrderByFechaHoraDesc(id).stream()
                .map(registro -> new HistorialPropuestaDTO(
                        registro.getFechaHora(),
                        ResponsablePublico.etiqueta(registro.getResponsable()),
                        registro.getAccion(),
                        registro.getCambiosJson()
                ))
                .toList();
    }

    @Transactional
    public void crearDebate(Debate debate, boolean esAdministrador, String emailResponsable) {
        validarImagenes(debate.getImagenes());
        Usuario responsable = obtenerResponsable(emailResponsable);
        Debate nuevo = Debate.builder()
                .titulo(debate.getTitulo())
                .descripcion(debate.getDescripcion())
                .imagenes(debate.getImagenes() == null ? new ArrayList<>() : new ArrayList<>(debate.getImagenes()))
                .estado(esAdministrador
                        ? (debate.getEstado() == null ? TipoEstado.EN_PROGRESO : debate.getEstado())
                        : TipoEstado.PENDIENTE)
                .build();
        Instant ahora = Instant.now();
        nuevo.setFechaCreacion(new java.util.Date());
        nuevo.setCreadoEn(ahora);
        nuevo.setCreadoPor(responsable);
        nuevo.setActualizadoEn(ahora);
        nuevo.setActualizadoPor(responsable);
        Debate guardado = debateRepo.save(nuevo);

        Map<String, Map<String, Object>> cambios = new LinkedHashMap<>();
        registrarCambio(cambios, "titulo", null, guardado.getTitulo());
        registrarCambio(cambios, "descripcion", null, guardado.getDescripcion());
        registrarCambio(cambios, "estado", null, guardado.getEstado());
        registrarCambio(cambios, "imagenes", List.of(), guardado.getImagenes());
        registrarHistorial(guardado, responsable, "CREACION", cambios);
    }

    @Transactional
    public void eliminarDebate(Long id) {
        Debate debate = debateRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El debate no existe."));
        if (tieneParticipaciones(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "DEBATE_CON_VOTOS");
        }
        debateRepo.delete(debate);
    }

    @Transactional
    public void editarDebate(Long id, Debate datos, boolean esAdministrador, String emailResponsable) {
        Debate existente = debateRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El debate no existe."));
        Usuario responsable = obtenerResponsable(emailResponsable);

        TipoEstado estadoNuevo = esAdministrador && datos.getEstado() != null
                ? datos.getEstado()
                : existente.getEstado();
        List<String> imagenesNuevas = datos.getImagenes() == null
                ? new ArrayList<>(existente.getImagenes())
                : new ArrayList<>(datos.getImagenes());
        validarImagenes(imagenesNuevas);

        Map<String, Map<String, Object>> cambios = new LinkedHashMap<>();
        registrarCambio(cambios, "titulo", existente.getTitulo(), datos.getTitulo());
        registrarCambio(cambios, "descripcion", existente.getDescripcion(), datos.getDescripcion());
        registrarCambio(cambios, "imagenes", new ArrayList<>(existente.getImagenes()), imagenesNuevas);
        boolean cambiaContenido = !cambios.isEmpty();

        // Con participaciones registradas el contenido es inmutable; el estado sigue siendo gestionable.
        if (cambiaContenido && tieneParticipaciones(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "DEBATE_CON_VOTOS_NO_EDITABLE");
        }
        registrarCambio(cambios, "estado", existente.getEstado(), estadoNuevo);
        if (cambios.isEmpty()) return;

        existente.setTitulo(datos.getTitulo());
        existente.setDescripcion(datos.getDescripcion());
        existente.setEstado(estadoNuevo);
        existente.setImagenes(imagenesNuevas);
        sellarActualizacion(existente, responsable);
        debateRepo.save(existente);
        registrarHistorial(existente, responsable,
                cambiaContenido ? "MODIFICACION" : "CAMBIO_ESTADO", cambios);
    }

    @Transactional
    public void cambiarEstado(Long id, TipoEstado estado, String emailResponsable) {
        Debate debate = debateRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El debate no existe."));
        Usuario responsable = obtenerResponsable(emailResponsable);
        Map<String, Map<String, Object>> cambios = new LinkedHashMap<>();
        registrarCambio(cambios, "estado", debate.getEstado(), estado);
        if (cambios.isEmpty()) return;
        debate.setEstado(estado);
        sellarActualizacion(debate, responsable);
        debateRepo.save(debate);
        registrarHistorial(debate, responsable, "CAMBIO_ESTADO", cambios);
    }

    private void sellarActualizacion(Debate debate, Usuario responsable) {
        debate.setActualizadoEn(Instant.now());
        debate.setActualizadoPor(responsable);
    }

    private boolean tieneParticipaciones(Long idDebate) {
        return participacionRepository.countByDebate_IdDebate(idDebate) > 0
                || votoRepository.existsByDebate_IdDebate(idDebate);
    }

    private DebateResponseDTO aResponse(Debate debate) {
        return new DebateResponseDTO(
                debate.getIdDebate(),
                debate.getTitulo(),
                debate.getDescripcion(),
                debate.getFechaCreacion(),
                debate.getEstado(),
                new ArrayList<>(debate.getImagenes()),
                debate.getCreadoEn(),
                ResponsablePublico.etiqueta(debate.getCreadoPor()),
                debate.getActualizadoEn(),
                ResponsablePublico.etiqueta(debate.getActualizadoPor()),
                tieneParticipaciones(debate.getIdDebate())
        );
    }

    private Usuario obtenerResponsable(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    private void registrarCambio(
            Map<String, Map<String, Object>> cambios,
            String campo,
            Object anterior,
            Object nuevo
    ) {
        if (Objects.equals(anterior, nuevo)) return;
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("anterior", anterior == null ? null : anterior.toString());
        valores.put("nuevo", nuevo == null ? null : nuevo.toString());
        cambios.put(campo, valores);
    }

    private void registrarHistorial(
            Debate debate,
            Usuario responsable,
            String accion,
            Map<String, Map<String, Object>> cambios
    ) {
        HistorialDebate historial = new HistorialDebate();
        historial.setDebate(debate);
        historial.setResponsable(responsable);
        historial.setAccion(accion);
        try {
            historial.setCambiosJson(objectMapper.writeValueAsString(cambios));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("No se pudo serializar el historial del debate.", error);
        }
        historialRepository.save(historial);
    }

    /** Limita la cantidad de imágenes y evita enlazar recursos externos o rutas arbitrarias. */
    private void validarImagenes(List<String> imagenes) {
        if (imagenes != null && (imagenes.size() > 5
                || imagenes.stream().anyMatch(imagen -> imagen == null || !imagen.startsWith("/imagenes/")))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Un debate puede tener hasta cinco imágenes cargadas en AlmaVota."
            );
        }
    }
}
