package com.almavota.controller;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.dto.RegistroRequestDTO;
import com.almavota.dto.EstadoCiudadanoDTO;
import com.almavota.dto.HistorialVerificacionDTO;
import com.almavota.dto.ResolucionVerificacionRequestDTO;
import com.almavota.dto.SolicitudVerificacionDTO;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.service.CiudadanoService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ciudadanos")
public class CiudadanoController {
    private final CiudadanoService ciudadanoService;

    public CiudadanoController(CiudadanoService ciudadanoService) {
        this.ciudadanoService = ciudadanoService;
    }

    @GetMapping("/traer")
    public List<SolicitudVerificacionDTO> traerCiudadanos(){
        return ciudadanoService.traerCiudadanos();
    }

    @GetMapping("/mia")
    public EstadoCiudadanoDTO miEstado(Authentication authentication) {
        return ciudadanoService.estadoActual(authentication.getName());
    }

    @GetMapping("/verificaciones")
    public List<SolicitudVerificacionDTO> solicitudes(
            @RequestParam(required = false) EstadoVerificacion estado
    ) {
        return ciudadanoService.solicitudes(estado);
    }

    @PutMapping("/verificaciones/{id}/resolver")
    public SolicitudVerificacionDTO resolver(
            @PathVariable Long id,
            @RequestBody ResolucionVerificacionRequestDTO request,
            Authentication authentication
    ) {
        return ciudadanoService.resolver(id, request, authentication.getName());
    }

    @GetMapping("/verificaciones/{id}/historial")
    public List<HistorialVerificacionDTO> historial(@PathVariable Long id) {
        return ciudadanoService.historial(id);
    }

    @GetMapping("traer/{id}")
    public SolicitudVerificacionDTO traerCiudadanoById(@PathVariable Long id){
        return ciudadanoService.traerCiudadanoDTO(id);
    }

    @PostMapping("/crear")
    public String crearCiudadano (@jakarta.validation.Valid @RequestBody RegistroRequestDTO ciudadano){
        ciudadanoService.crearCiudadano(ciudadano);
        return "Ciudadano creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarCiudadado(@PathVariable Long id){
        ciudadanoService.eliminarCiudadano(id);
        return "Ciudadano eliminado correctamente";
    }

    @PutMapping("/editar/{id}")
    public String editarCiudadano(@PathVariable Long id, @RequestBody DatosCuentaDTO datos){
        ciudadanoService.editarCiudadano(id, datos);
        return "Ciudadano modificado con éxito";
    }
}
