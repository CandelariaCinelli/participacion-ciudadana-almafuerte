package com.almavota.controller;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.entity.Administrador;
import com.almavota.service.AdministradorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/administradores")
public class AdministradorController {

    private final AdministradorService administradorService;

    public AdministradorController(AdministradorService administradorService) {
        this.administradorService = administradorService;
    }

    @GetMapping("/traer")
    public List<Administrador> traerAdministradores(){
        return administradorService.traerAdministradores();
    }

    @GetMapping("traer/{id}")
    public Administrador traerAdministradorById(@PathVariable Long id){
        return administradorService.traerAdministrador(id);
    }

    @PostMapping("/crear")
    public String crearAdiministrador (@RequestBody DatosCuentaDTO datos){
        administradorService.crearAdministrador(datos);
        return "Administrador creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarAdministrador (@PathVariable Long id){
        administradorService.eliminarAdministrador(id);
        return "Administrador eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarAdministrador (@PathVariable Long id, @RequestBody DatosCuentaDTO datos){
        administradorService.editarAdministrador(id, datos);
        return "Administrador modificado con éxito";
    }
}
