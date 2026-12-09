package com.almavota.service;

import com.almavota.dto.PropuestaAdjuntoResponseDTO;
import com.almavota.dto.HistorialPropuestaDTO;
import com.almavota.dto.PropuestaRequestDTO;
import com.almavota.dto.PropuestaResponseDTO;
import com.almavota.entity.HistorialPropuesta;
import com.almavota.entity.Propuesta;
import com.almavota.entity.Usuario;
import com.almavota.enums.TipoEstado;
import com.almavota.repository.HistorialPropuestaRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.PropuestaAdjuntoRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.repository.VotoPropuestaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PropuestaService {
    private final PropuestaRepository propuestaRepo;
    private final NotificacionesPushService notificacionesPushService;
    private final PropuestaAdjuntoRepository propuestaAdjuntoRepository;
    private final PropuestaAdjuntoService propuestaAdjuntoService;
    private final VotoPropuestaRepository votoRepository;
    private final ParticipacionRepository participacionRepository;
    private final HistorialPropuestaRepository historialRepository;
    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    public PropuestaService(
            PropuestaRepository propuestaRepo,
            NotificacionesPushService notificacionesPushService,
            PropuestaAdjuntoRepository propuestaAdjuntoRepository,
            PropuestaAdjuntoService propuestaAdjuntoService,
            VotoPropuestaRepository votoRepository,
            ParticipacionRepository participacionRepository,
            HistorialPropuestaRepository historialRepository,
            UsuarioRepository usuarioRepository,
            ObjectMapper objectMapper
    ) {
        this.propuestaRepo = propuestaRepo;
        this.notificacionesPushService = notificacionesPushService;
        this.propuestaAdjuntoRepository = propuestaAdjuntoRepository;
        this.propuestaAdjuntoService = propuestaAdjuntoService;
        this.votoRepository = votoRepository;
        this.participacionRepository = participacionRepository;
        this.historialRepository = historialRepository;
        this.usuarioRepository = usuarioRepository;
        this.objectMapper = objectMapper;
    }

    //Traer todas las propuestas usando ResponseDTO
    @Transactional(readOnly = true)
    public List<PropuestaResponseDTO> traerPropuestas() {

        List<Propuesta> propuestas = propuestaRepo.findAll();
        Map<Long, List<PropuestaAdjuntoResponseDTO>> adjuntosPorPropuesta =
                propuestas.isEmpty()
                        ? Map.of()
                        : propuestaAdjuntoRepository.findAllByPropuesta_IdPropuestaIn(
                                        propuestas.stream().map(Propuesta::getIdPropuesta).toList())
                                .stream()
                                .collect(Collectors.groupingBy(
                                        adjunto -> adjunto.getPropuesta().getIdPropuesta(),
                                        Collectors.mapping(this::aResponse, Collectors.toList())
                                ));

        return propuestas.stream().map(propuesta -> {

            PropuestaResponseDTO dto = aResponse(propuesta);
            dto.setAdjuntos(adjuntosPorPropuesta.getOrDefault(propuesta.getIdPropuesta(), List.of()));
            return dto;
        }).toList();
    }

    private void validarDatosPropuesta(
            String titulo,
            String descripcion,
            com.almavota.enums.TipoCategoria categoria
    ) {
        if (titulo == null || titulo.isBlank() || titulo.length() > 255
                || descripcion == null || descripcion.isBlank() || descripcion.length() > 2000
                || categoria == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La propuesta requiere título, descripción (hasta 2000 caracteres) y categoría válidos."
            );
        }
    }

    @Transactional(readOnly = true)
    public PropuestaResponseDTO traerPropuesta(Long id) {
        return propuestaRepo.findById(id)
                .map(this::aResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La propuesta no existe."));
    }

    @Transactional(readOnly = true)
    public List<HistorialPropuestaDTO> historial(Long id) {
        if (!propuestaRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La propuesta no existe.");
        }
        return historialRepository.findAllByPropuesta_IdPropuestaOrderByFechaHoraDesc(id).stream()
                .map(registro -> new HistorialPropuestaDTO(
                        registro.getFechaHora(),
                        ResponsablePublico.etiqueta(registro.getResponsable()),
                        registro.getAccion(),
                        registro.getCambiosJson()
                ))
                .toList();
    }

    public List<PropuestaAdjuntoResponseDTO> listarAdjuntos(Long idPropuesta) {
        return propuestaAdjuntoService.listar(idPropuesta);
    }

    public PropuestaAdjuntoDescarga obtenerDescargaAdjunto(Long idPropuesta, Long idAdjunto) {
        return propuestaAdjuntoService.obtenerDescarga(idPropuesta, idAdjunto);
    }

    private PropuestaResponseDTO aResponse(Propuesta propuesta) {
        PropuestaResponseDTO dto = new PropuestaResponseDTO();
        dto.setId_propuesta(propuesta.getIdPropuesta());
        dto.setTitulo(propuesta.getTitulo());
        dto.setDescripcion(propuesta.getDescripcion());
        dto.setFechaCreacion(propuesta.getFechaCreacion());
        dto.setEstado(propuesta.getEstado());
        dto.setCategoria(propuesta.getCategoria());
        dto.setImagenes(propuesta.getImagenes());
        dto.setCreadoEn(propuesta.getCreadoEn());
        dto.setCreadoPor(ResponsablePublico.etiqueta(propuesta.getCreadoPor()));
        dto.setActualizadoEn(propuesta.getActualizadoEn());
        dto.setActualizadoPor(ResponsablePublico.etiqueta(propuesta.getActualizadoPor()));
        dto.setTieneVotos(tieneParticipaciones(propuesta.getIdPropuesta()));
        return dto;
    }

    private PropuestaAdjuntoResponseDTO aResponse(com.almavota.entity.PropuestaAdjunto adjunto) {
        return new PropuestaAdjuntoResponseDTO(
                adjunto.getIdAdjunto(),
                adjunto.getNombreArchivo(),
                adjunto.getTipoMime(),
                adjunto.getTamanoBytes(),
                "/propuestas/" + adjunto.getPropuesta().getIdPropuesta()
                        + "/adjuntos/" + adjunto.getIdAdjunto()
        );
    }
    //Eliminar propuesta
    @Transactional
    public void eliminarPropuesta(Long id) {
        Propuesta propuesta = propuestaRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La propuesta ya no existe."));
        // Los votos son inmutables y auditables: no se borran para forzar la eliminación.
        if (tieneParticipaciones(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "PROPUESTA_CON_VOTOS");
        }
        propuestaAdjuntoService.eliminarDePropuesta(id);
        propuestaRepo.delete(propuesta);
    }
    //Editar propuesta
    @Transactional
    public void editarPropuesta(Long id, Propuesta propuesta, String emailResponsable) {
        Propuesta existente = propuestaRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La propuesta no existe."));
        if (tieneParticipaciones(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "PROPUESTA_CON_VOTOS_NO_EDITABLE");
        }
        validarDatosPropuesta(propuesta.getTitulo(), propuesta.getDescripcion(), propuesta.getCategoria());
        validarImagenes(propuesta.getImagenes());
        Usuario responsable = obtenerResponsable(emailResponsable);
        Map<String, Map<String, Object>> cambios = new LinkedHashMap<>();
        registrarCambio(cambios, "titulo", existente.getTitulo(), propuesta.getTitulo());
        registrarCambio(cambios, "descripcion", existente.getDescripcion(), propuesta.getDescripcion());
        registrarCambio(cambios, "fechaCreacion", existente.getFechaCreacion(), propuesta.getFechaCreacion());
        registrarCambio(cambios, "categoria", existente.getCategoria(), propuesta.getCategoria());
        if (propuesta.getImagenes() != null) {
            registrarCambio(cambios, "imagenes", existente.getImagenes(), propuesta.getImagenes());
        }
        TipoEstado estadoNuevo = propuesta.getEstado() == null ? existente.getEstado() : propuesta.getEstado();
        registrarCambio(cambios, "estado", existente.getEstado(), estadoNuevo);

        TipoEstado estadoAnterior = existente.getEstado();
        existente.setTitulo(propuesta.getTitulo());
        existente.setDescripcion(propuesta.getDescripcion());
        if (propuesta.getFechaCreacion() != null) existente.setFechaCreacion(propuesta.getFechaCreacion());
        existente.setEstado(estadoNuevo);
        existente.setCategoria(propuesta.getCategoria());
        if (propuesta.getImagenes() != null) existente.setImagenes(propuesta.getImagenes());
        existente.setActualizadoEn(Instant.now());
        existente.setActualizadoPor(responsable);
        propuestaRepo.save(existente);
        if (!cambios.isEmpty()) registrarHistorial(existente, responsable, "MODIFICACION", cambios);
        notificarSiSeActivo(existente, estadoAnterior);
    }

    @Transactional
    public void editarPropuesta(Long id, Propuesta propuesta, List<MultipartFile> adjuntos, String emailResponsable) {
        editarPropuesta(id, propuesta, emailResponsable);
        Propuesta existente = propuestaRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La propuesta no existe."));
        List<PropuestaAdjuntoResponseDTO> nuevos = propuestaAdjuntoService.guardar(existente, adjuntos);
        if (!nuevos.isEmpty()) {
            Map<String, Map<String, Object>> cambiosAdjuntos = new LinkedHashMap<>();
            registrarCambio(cambiosAdjuntos, "adjuntos", "sin los archivos nuevos", nuevos.stream()
                    .map(PropuestaAdjuntoResponseDTO::getNombreArchivo).toList());
            registrarHistorial(existente, obtenerResponsable(emailResponsable), "MODIFICACION", cambiosAdjuntos);
        }
    }

    //Cambiar estado de propuesta
    @Transactional
    public void cambiarEstado(Long id, TipoEstado estado, String emailResponsable) {
        Propuesta propuesta = propuestaRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La propuesta no existe."));
        TipoEstado anterior = propuesta.getEstado();
        Usuario responsable = obtenerResponsable(emailResponsable);
        if (anterior != estado) {
            propuesta.setEstado(estado);
            propuesta.setActualizadoEn(Instant.now());
            propuesta.setActualizadoPor(responsable);
            propuestaRepo.save(propuesta);
            Map<String, Map<String, Object>> cambios = new LinkedHashMap<>();
            registrarCambio(cambios, "estado", anterior, estado);
            registrarHistorial(propuesta, responsable, "CAMBIO_ESTADO", cambios);
            notificarSiSeActivo(propuesta, anterior);
        }
    }

    //Usado para test, crear propuestas sin archivos adjuntos
    @Transactional
    public void crearPropuesta(PropuestaRequestDTO propuestaDTO, boolean esAdministrador) {
        crearPropuesta(propuestaDTO, esAdministrador, List.of(), null);
    }

    //Crea una propuesta con la posibilidad de incluir archivos adjuntos
    @Transactional
    public void crearPropuesta(
            PropuestaRequestDTO propuestaDTO,
            boolean esAdministrador,
            List<MultipartFile> adjuntos,
            String emailResponsable
    ) {
        //Valida los datos de la propuesta y las imágenes adjuntas antes de crear la entidad
        validarDatosPropuesta(propuestaDTO.getTitulo(), propuestaDTO.getDescripcion(), propuestaDTO.getCategoria());
        validarImagenes(propuestaDTO.getImagenes());
        Usuario responsable = emailResponsable == null ? null : obtenerResponsable(emailResponsable);
        Propuesta propuesta = new Propuesta();

        propuesta.setTitulo(propuestaDTO.getTitulo());
        propuesta.setDescripcion(propuestaDTO.getDescripcion());
        propuesta.setFechaCreacion(propuestaDTO.getFechaCreacion() == null
                ? LocalDate.now()
                : propuestaDTO.getFechaCreacion());
        propuesta.setEstado(esAdministrador
                ? (propuestaDTO.getEstado() == null ? TipoEstado.PENDIENTE : propuestaDTO.getEstado())
                : TipoEstado.PENDIENTE);
        propuesta.setCategoria(propuestaDTO.getCategoria());
        propuesta.setImagenes(propuestaDTO.getImagenes() == null
                ? List.of()
                : propuestaDTO.getImagenes());
        propuesta.setCreadoPor(responsable);
        propuesta.setActualizadoPor(responsable);

        //Crea y guarda la entidad Propuesta en la base de datos
        Propuesta guardada = propuestaRepo.save(propuesta);
        //Guarda los archivos adjuntos asociados a la propuesta recién creada
        propuestaAdjuntoService.guardar(guardada, adjuntos);
        if (responsable != null) {
            //Registra los cambios realizados en la propuesta para el historial
            Map<String, Map<String, Object>> cambios = new LinkedHashMap<>();
            registrarCambio(cambios, "titulo", null, guardada.getTitulo());
            registrarCambio(cambios, "descripcion", null, guardada.getDescripcion());
            registrarCambio(cambios, "categoria", null, guardada.getCategoria());
            registrarCambio(cambios, "estado", null, guardada.getEstado());
            registrarCambio(cambios, "imagenes", List.of(), guardada.getImagenes());
            registrarHistorial(guardada, responsable, "CREACION", cambios);
        }
        if (guardada.getEstado() == TipoEstado.EN_PROGRESO) {
            notificacionesPushService.enviarNuevaConsulta(guardada.getIdPropuesta(), guardada.getTitulo());
        }
    }

    private Usuario obtenerResponsable(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    private boolean tieneParticipaciones(Long idPropuesta) {
        return votoRepository.existsByPropuesta_IdPropuesta(idPropuesta)
                || participacionRepository.countByPropuesta_IdPropuesta(idPropuesta) > 0;
    }

    //Registra un cambio en un campo específico de la propuesta, comparando el valor anterior con el nuevo.
    private void registrarCambio(
            Map<String, Map<String, Object>> cambios,
            String campo,
            Object anterior,
            Object nuevo
    ) {
        if (java.util.Objects.equals(anterior, nuevo)) return;
        Map<String, Object> valores = new LinkedHashMap<>();
        valores.put("anterior", anterior == null ? null : anterior.toString());
        valores.put("nuevo", nuevo == null ? null : nuevo.toString());
        cambios.put(campo, valores);
    }

    private void registrarHistorial(
            Propuesta propuesta,
            Usuario responsable,
            String accion,
            Map<String, Map<String, Object>> cambios
    ) {
        HistorialPropuesta historial = new HistorialPropuesta();
        historial.setPropuesta(propuesta);
        historial.setResponsable(responsable);
        historial.setAccion(accion);
        try {
            historial.setCambiosJson(objectMapper.writeValueAsString(cambios));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("No se pudo serializar el historial de la propuesta.", error);
        }
        historialRepository.save(historial);
    }

    private void notificarSiSeActivo(Propuesta propuesta, TipoEstado estadoAnterior) {
        if (estadoAnterior != TipoEstado.EN_PROGRESO && propuesta.getEstado() == TipoEstado.EN_PROGRESO) {
            notificacionesPushService.enviarNuevaConsulta(propuesta.getIdPropuesta(), propuesta.getTitulo());
        }
    }

    /** Evita asociar más de cinco rutas o referencias ajenas a los archivos subidos por la plataforma. */
    private void validarImagenes(List<String> imagenes) {
        if (imagenes != null && (imagenes.size() > 5
                || imagenes.stream().anyMatch(imagen -> imagen == null || !imagen.startsWith("/imagenes/")))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Una iniciativa puede tener hasta cinco imágenes cargadas en AlmaVota."
            );
        }
    }
}
