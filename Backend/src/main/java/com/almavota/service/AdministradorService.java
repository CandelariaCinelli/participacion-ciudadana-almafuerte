package com.almavota.service;

import com.almavota.entity.Administrador;
import com.almavota.repository.AdministradorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdministradorService {

    @Autowired
    private AdministradorRepository administradorRepo;

    public List<Administrador> traerAdministradores() {
        return administradorRepo.findAll();
    }

    public Administrador traerAdministrador(Long id) {
        return administradorRepo.findById(id).orElse(null);
    }

    public void crearAdministrador(Administrador administrador) {
        administradorRepo.save(administrador);
    }

    public void eliminarAdministrador(Long id) {
        administradorRepo.deleteById(id);
    }

    public void editarAdministrador(Long id, Administrador administrador) {

        Administrador admin = this.traerAdministrador(id);
        admin.setNombre(administrador.getNombre());
        admin.setEmail(administrador.getEmail());
        admin.setPassword(administrador.getPassword());

        administradorRepo.save(admin);
    }

}
