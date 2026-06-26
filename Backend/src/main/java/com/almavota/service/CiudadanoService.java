package com.almavota.service;

import com.almavota.entity.Ciudadano;
import com.almavota.repository.CiudadanoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CiudadanoService {
    @Autowired
    private CiudadanoRepository ciudadanoRepo;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public List<Ciudadano> traerCiudadanos() {
        return ciudadanoRepo.findAll();
    }
    public Ciudadano traerCiudadano(Long id) {
        return ciudadanoRepo.findById(id).orElse(null);
    }
    public void eliminarCiudadano(Long id) {
        ciudadanoRepo.deleteById(id);
    }
    public void editarCiudadano(Long id, Ciudadano ciudadano) {
        Ciudadano ciud = this.traerCiudadano(id);
        ciud.setNombre(ciudadano.getNombre());
        ciud.setEmail(ciudadano.getEmail());
        ciud.setPassword(passwordEncoder.encode(ciud.getPassword()));
        ciudadanoRepo.save(ciud);
    }
}
