package com.almavota.controller;

import com.almavota.entity.Administrador;
import com.almavota.service.AdministradorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/administradores")
public class AdministradorController {

    @Autowired
    private AdministradorService administradorService;

    @GetMapping("/traer")
    public List<Administrador> traerAdministradores(){
        return administradorService.traerAdministradores();
    }

    @GetMapping("traer/{id}")
    public Administrador traerAdministradorById(@PathVariable Long id){
        return administradorService.traerAdministrador(id);
    }

    @PostMapping("/crear")
    public String crearAdiministrador (@RequestBody Administrador administrador){
        administradorService.crearAdministrador(administrador);
        return "Administrador creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarAdministrador (@PathVariable Long id){
        administradorService.eliminarAdministrador(id);
        return "Administrador eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarAdministrador (@PathVariable Long id, @RequestBody Administrador administrador){
        administradorService.editarAdministrador(id, administrador);
        return "Administrador modificado con éxito";
    }

}
