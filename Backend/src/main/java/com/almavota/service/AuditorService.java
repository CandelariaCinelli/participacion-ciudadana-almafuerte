package com.almavota.service;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.entity.Auditor;
import com.almavota.enums.TipoRol;
import com.almavota.repository.AuditorRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.validation.CorreoDisponible;
import com.almavota.validation.CorreoElectronico;
import com.almavota.validation.PoliticaPassword;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AuditorService {

    private final AuditorRepository auditorRepo;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AuditorService(
            AuditorRepository auditorRepo,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.auditorRepo = auditorRepo;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Auditor> traerAuditores() {
        return auditorRepo.findAll();
    }

    public Auditor traerAuditor(Long id) {
        return auditorRepo.findById(id).orElse(null);
    }

    public void crearAuditor(DatosCuentaDTO datos) {
        String correo = CorreoElectronico.validar(datos.getEmail());
        PoliticaPassword.exigir(datos.getPassword());
        CorreoDisponible.exigir(usuarioRepository, correo, null);

        Auditor auditor = new Auditor();
        auditor.setNombre(datos.getNombre());
        auditor.setEmail(correo);
        auditor.setPassword(passwordEncoder.encode(datos.getPassword()));
        auditor.setRol(TipoRol.AUDITOR);
        auditorRepo.save(auditor);
    }

    public void eliminarAuditor(Long id) {
        if (!auditorRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Auditor no encontrado.");
        }
        auditorRepo.deleteById(id);
    }

    public void editarAuditor(Long id, DatosCuentaDTO datos) {
        Auditor aud = this.traerAuditor(id);
        if (aud == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Auditor no encontrado.");
        }
        String correo = CorreoElectronico.validar(datos.getEmail());
        CorreoDisponible.exigir(usuarioRepository, correo, id);

        aud.setNombre(datos.getNombre());
        aud.setEmail(correo);
        if (datos.getPassword() != null && !datos.getPassword().isBlank()) {
            PoliticaPassword.exigir(datos.getPassword());
            aud.setPassword(passwordEncoder.encode(datos.getPassword()));
        }
        auditorRepo.save(aud);
    }
}
