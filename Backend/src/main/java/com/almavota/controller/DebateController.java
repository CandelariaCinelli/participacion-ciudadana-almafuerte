package com.almavota.controller;

import com.almavota.dto.DebateResponseDTO;
import com.almavota.dto.HistorialPropuestaDTO;
import com.almavota.entity.Debate;
import com.almavota.enums.TipoEstado;
import com.almavota.service.DebateService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/debates")
public class DebateController {

    private final DebateService debateService;

    public DebateController(DebateService debateService) {
        this.debateService = debateService;
    }

    @GetMapping("/traer")
    public List<DebateResponseDTO> traerDebates(){
        return debateService.traerDebates();
    }

    @GetMapping("/traer/{id}")
    public DebateResponseDTO traerDebate(@PathVariable Long id){
        return debateService.traerDebate(id);
    }

    @GetMapping("/{id}/historial")
    public List<HistorialPropuestaDTO> historial(@PathVariable Long id) {
        return debateService.historial(id);
    }

    @PostMapping("/crear")
    public String crearDebate(@RequestBody Debate debate, Authentication authentication){
        debateService.crearDebate(debate, esAdministrador(authentication), authentication.getName());
        return "Debate creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarDebate(@PathVariable Long id){
        debateService.eliminarDebate(id);
        return "Debate eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarDebate(@PathVariable Long id, @RequestBody Debate debate, Authentication authentication) {
        debateService.editarDebate(id, debate, esAdministrador(authentication), authentication.getName());
        return "Debate editado correctamente";
    }

    @PutMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam TipoEstado estado,
                                Authentication authentication) {
        debateService.cambiarEstado(id, estado, authentication.getName());
        return "Estado del debate actualizado";
    }

    private boolean esAdministrador(Authentication authentication) {
        return authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
    }
}
