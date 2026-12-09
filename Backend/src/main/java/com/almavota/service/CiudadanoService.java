package com.almavota.service;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.dto.EstadoCiudadanoDTO;
import com.almavota.dto.HistorialVerificacionDTO;
import com.almavota.dto.ResolucionVerificacionRequestDTO;
import com.almavota.dto.ResumenVerificacionesDTO;
import com.almavota.dto.SolicitudVerificacionDTO;
import com.almavota.entity.Administrador;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.HistorialVerificacion;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoRol;
import com.almavota.repository.AdministradorRepository;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.HistorialVerificacionRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.validation.CorreoDisponible;
import com.almavota.validation.CorreoElectronico;
import com.almavota.validation.PoliticaPassword;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class CiudadanoService {
    private final CiudadanoRepository ciudadanoRepo;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdministradorRepository administradorRepository;
    private final HistorialVerificacionRepository historialRepository;
    private final ParticipacionRepository participacionRepository;
    private final ParticipacionDebateRepository participacionDebateRepository;

    public CiudadanoService(
            CiudadanoRepository ciudadanoRepo,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            AdministradorRepository administradorRepository,
            HistorialVerificacionRepository historialRepository,
            ParticipacionRepository participacionRepository,
            ParticipacionDebateRepository participacionDebateRepository
    ) {
        this.ciudadanoRepo = ciudadanoRepo;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.administradorRepository = administradorRepository;
        this.historialRepository = historialRepository;
        this.participacionRepository = participacionRepository;
        this.participacionDebateRepository = participacionDebateRepository;
    }

    @Transactional(readOnly = true)
    public List<SolicitudVerificacionDTO> traerCiudadanos() {
        return ciudadanoRepo.findAllByOrderByFechaRegistroDesc().stream()
                .map(this::aSolicitud)
                .toList();
    }
    @Transactional(readOnly = true)
    public SolicitudVerificacionDTO traerCiudadanoDTO(Long id) {
        Ciudadano ciudadano = ciudadanoRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ciudadano no encontrado."));
        return aSolicitud(ciudadano);
    }
    public Ciudadano traerCiudadano(Long id) {
        return ciudadanoRepo.findById(id).orElse(null);
    }
    public void crearCiudadano(RegistroRequestDTO dto) {
        if (dto.getNombre() == null || dto.getNombre().isBlank()
                || dto.getEmail() == null || dto.getEmail().isBlank()
                || dto.getDni() == null || dto.getDni().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Revisá los datos del ciudadano.");
        }
        PoliticaPassword.exigir(dto.getPassword());
        String correo = CorreoElectronico.validar(dto.getEmail());
        CorreoDisponible.exigir(usuarioRepository, correo, null);

        Ciudadano ciudadano = new Ciudadano();

        ciudadano.setNombre(dto.getNombre());
        ciudadano.setDni(dto.getDni());
        ciudadano.setEmail(correo);

        ciudadano.setPassword(passwordEncoder.encode(dto.getPassword()));
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setEstadoVerificacion(EstadoVerificacion.PENDIENTE);

        try {
            ciudadanoRepo.saveAndFlush(ciudadano);
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con esos datos.", error);
        }
    }
    @Transactional
    public void eliminarCiudadano(Long id) {
        if (participacionRepository.countByCiudadano_IdUsuario(id) > 0
                || participacionDebateRepository.countByCiudadano_IdUsuario(id) > 0) {
            throw conflictoPorParticipaciones();
        }
        try {
            ciudadanoRepo.deleteById(id);
            ciudadanoRepo.flush();
        } catch (DataIntegrityViolationException ex) {
            throw conflictoPorParticipaciones();
        }
    }

    private ResponseStatusException conflictoPorParticipaciones() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "No se puede eliminar el ciudadano porque tiene participaciones registradas. "
                        + "Se conservan para mantener el historial de votación.");
    }
    public void editarCiudadano(Long id, DatosCuentaDTO datos) {
        Ciudadano ciud = this.traerCiudadano(id);
        if (ciud == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ciudadano no encontrado.");
        }
        if (datos.getNombre() == null || datos.getNombre().isBlank() || datos.getNombre().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Revisá los datos del ciudadano.");
        }
        String correo = CorreoElectronico.validar(datos.getEmail());
        CorreoDisponible.exigir(usuarioRepository, correo, id);

        ciud.setNombre(datos.getNombre());
        ciud.setEmail(correo);
        if (datos.getPassword() != null && !datos.getPassword().isBlank()) {
            PoliticaPassword.exigir(datos.getPassword());
            ciud.setPassword(passwordEncoder.encode(datos.getPassword()));
        }
        ciudadanoRepo.save(ciud);
    }

    @Transactional(readOnly = true)
    public EstadoCiudadanoDTO estadoActual(String email) {
        Ciudadano ciudadano = ciudadanoRepo.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        return new EstadoCiudadanoDTO(
                ciudadano.getEstadoVerificacion(),
                ciudadano.getFechaRegistro(),
                ciudadano.getFechaResolucion(),
                ciudadano.getMotivoRechazo()
        );
    }

    @Transactional(readOnly = true)
    public List<SolicitudVerificacionDTO> solicitudes(EstadoVerificacion estado) {
        List<Ciudadano> ciudadanos = estado == null
                ? ciudadanoRepo.findAllByOrderByFechaRegistroDesc()
                : ciudadanoRepo.findAllByEstadoVerificacionOrderByFechaRegistroAsc(estado);
        return ciudadanos.stream().map(this::aSolicitud).toList();
    }

    @Transactional
    public SolicitudVerificacionDTO resolver(
            Long idCiudadano,
            ResolucionVerificacionRequestDTO request,
            String emailAdministrador
    ) {
        if (request.getEstado() != EstadoVerificacion.VERIFICADO
                && request.getEstado() != EstadoVerificacion.RECHAZADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La resolución debe ser VERIFICADO o RECHAZADO.");
        }
        String motivo = request.getMotivo() == null ? "" : request.getMotivo().trim();
        if (motivo.length() > 500 || (request.getEstado() == EstadoVerificacion.RECHAZADO && motivo.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rechazo requiere un motivo de hasta 500 caracteres.");
        }
        Administrador administrador = administradorRepository.findByEmail(emailAdministrador)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        Ciudadano ciudadano = ciudadanoRepo.findByIdForUpdate(idCiudadano)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ciudadano no encontrado."));
        if (ciudadano.getEstadoVerificacion() != EstadoVerificacion.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La solicitud ya fue resuelta.");
        }

        EstadoVerificacion anterior = ciudadano.getEstadoVerificacion();
        Instant ahora = Instant.now();
        ciudadano.setEstadoVerificacion(request.getEstado());
        ciudadano.setFechaResolucion(ahora);
        ciudadano.setAdministradorResolucion(administrador);
        ciudadano.setMotivoRechazo(request.getEstado() == EstadoVerificacion.RECHAZADO ? motivo : null);
        ciudadanoRepo.save(ciudadano);

        HistorialVerificacion historial = new HistorialVerificacion();
        historial.setCiudadano(ciudadano);
        historial.setEstadoAnterior(anterior);
        historial.setEstadoNuevo(request.getEstado());
        historial.setAdministrador(administrador);
        historial.setFechaResolucion(ahora);
        historial.setMotivo(motivo.isBlank() ? null : motivo);
        historialRepository.save(historial);
        return aSolicitud(ciudadano);
    }

    @Transactional(readOnly = true)
    public List<HistorialVerificacionDTO> historial(Long idCiudadano) {
        if (!ciudadanoRepo.existsById(idCiudadano)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ciudadano no encontrado.");
        }
        return historialRepository.findAllByCiudadano_IdUsuarioOrderByFechaResolucionDesc(idCiudadano).stream()
                .map(registro -> new HistorialVerificacionDTO(
                        registro.getEstadoAnterior(),
                        registro.getEstadoNuevo(),
                        registro.getAdministrador().getNombre(),
                        registro.getFechaResolucion(),
                        registro.getMotivo()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumenVerificacionesDTO resumenVerificaciones() {
        return new ResumenVerificacionesDTO(
                ciudadanoRepo.countByEstadoVerificacion(EstadoVerificacion.PENDIENTE),
                ciudadanoRepo.countByEstadoVerificacion(EstadoVerificacion.VERIFICADO),
                ciudadanoRepo.countByEstadoVerificacion(EstadoVerificacion.RECHAZADO)
        );
    }

    private SolicitudVerificacionDTO aSolicitud(Ciudadano ciudadano) {
        return new SolicitudVerificacionDTO(
                ciudadano.getIdUsuario(),
                ciudadano.getNombre(),
                ciudadano.getEmail(),
                ciudadano.getDni(),
                ciudadano.getEstadoVerificacion(),
                ciudadano.getFechaRegistro(),
                ciudadano.getFechaResolucion(),
                ciudadano.getMotivoRechazo(),
                ciudadano.getAdministradorResolucion() == null
                        ? null
                        : ciudadano.getAdministradorResolucion().getNombre(),
                participacionRepository.countByCiudadano_IdUsuario(ciudadano.getIdUsuario())
        );
    }
}
