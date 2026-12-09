package com.almavota.service;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.entity.Administrador;
import com.almavota.enums.TipoRol;
import com.almavota.repository.AdministradorRepository;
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
public class AdministradorService {

    private final AdministradorRepository administradorRepo;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AdministradorService(
            AdministradorRepository administradorRepo,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.administradorRepo = administradorRepo;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Administrador> traerAdministradores() {
        return administradorRepo.findAll();
    }

    public Administrador traerAdministrador(Long id) {
        return administradorRepo.findById(id).orElse(null);
    }

    public void crearAdministrador(DatosCuentaDTO datos) {
        String correo = CorreoElectronico.validar(datos.getEmail());
        PoliticaPassword.exigir(datos.getPassword());
        CorreoDisponible.exigir(usuarioRepository, correo, null);

        Administrador administrador = new Administrador();
        administrador.setNombre(datos.getNombre());
        administrador.setEmail(correo);
        administrador.setPassword(passwordEncoder.encode(datos.getPassword()));
        administrador.setRol(TipoRol.ADMINISTRADOR);
        administradorRepo.save(administrador);
    }

    public void eliminarAdministrador(Long id) {
        if (!administradorRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Administrador no encontrado.");
        }
        administradorRepo.deleteById(id);
    }

    public void editarAdministrador(Long id, DatosCuentaDTO datos) {
        Administrador admin = traerAdministrador(id);
        if (admin == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Administrador no encontrado.");
        }
        String correo = CorreoElectronico.validar(datos.getEmail());
        CorreoDisponible.exigir(usuarioRepository, correo, id);

        admin.setNombre(datos.getNombre());
        admin.setEmail(correo);
        if (datos.getPassword() != null && !datos.getPassword().isBlank()) {
            PoliticaPassword.exigir(datos.getPassword());
            admin.setPassword(passwordEncoder.encode(datos.getPassword()));
        }
        administradorRepo.save(admin);
    }
}
