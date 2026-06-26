package com.almavota.controller;

import com.almavota.entity.Ciudadano;
import com.almavota.service.CiudadanoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ciudadanos")
public class CiudadanoController {
    @Autowired
    private CiudadanoService ciudadanoService;

    @GetMapping("/traer")
    public List<Ciudadano> traerCiudadanos(){
        return ciudadanoService.traerCiudadanos();
    }

    @GetMapping("traer/{id}")
    public Ciudadano traerCiudadanoById(@PathVariable Long id){
        return ciudadanoService.traerCiudadano(id);
    }



    @DeleteMapping("/eliminar/{id}")
    public String eliminarCiudadado(@PathVariable Long id){
        ciudadanoService.eliminarCiudadano(id);
        return "Ciudadano eliminado correctamente";
    }

    @PutMapping("/editar/{id}")
    public String editarCiudadano(@PathVariable Long id, @RequestBody Ciudadano ciudadano){
        ciudadanoService.editarCiudadano(id, ciudadano);
        return "Ciudadano modificado con éxito";
    }
}
