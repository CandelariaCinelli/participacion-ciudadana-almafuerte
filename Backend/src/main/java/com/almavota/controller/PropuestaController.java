package com.almavota.controller;

import com.almavota.dto.PropuestaRequestDTO;
import com.almavota.dto.PropuestaResponseDTO;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoEstado;
import com.almavota.service.PropuestaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/propuestas")
public class PropuestaController {

    @Autowired
    private PropuestaService propuestaService;

    @GetMapping("/traer")
    public List<PropuestaResponseDTO> traerPropuestas(){
        return propuestaService.traerPropuestas();
    }

    @GetMapping("/traer/{id}")
    public Propuesta traerPropuestaById(@PathVariable Long id){
        return propuestaService.traerPropuesta(id);
    }

    @PostMapping("/crear")
    public String crearPropuesta(@RequestBody PropuestaRequestDTO propuestaDTO) {
        propuestaService.crearPropuesta(propuestaDTO);
        return "Propuesta creada con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarPropuesta (@PathVariable Long id){
        propuestaService.eliminarPropuesta(id);
        return "Propuesta eliminada con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarPropuesta(@PathVariable Long id, @RequestBody Propuesta propuesta){
        propuestaService.editarPropuesta(id, propuesta);
        return "Propuesta editada con éxito";
    }
    @PutMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam TipoEstado estado){

        propuestaService.cambiarEstado(id, estado);

        return "Estado actualizado correctamente";
    }
}
