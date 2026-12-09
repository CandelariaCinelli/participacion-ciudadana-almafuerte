package com.almavota.controller;

import com.almavota.dto.ComentarioRequestDTO;
import com.almavota.dto.ComentarioResponseDTO;
import com.almavota.enums.TipoContenido;
import com.almavota.service.ComentarioService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/comentarios")
public class ComentarioController {

    private final ComentarioService comentarioService;

    public ComentarioController(ComentarioService comentarioService) {
        this.comentarioService = comentarioService;
    }

    /** Expone los comentarios del contenido para que cualquier visitante pueda leerlos. */
    @GetMapping("/contenido")
    public List<ComentarioResponseDTO> traerPorContenido(
            @RequestParam TipoContenido tipo,
            @RequestParam Long id
    ) {
        return comentarioService.listarPorContenido(tipo, id);
    }

    /** Publica un comentario con la identidad obtenida de la sesión autenticada. */
    @PostMapping("/contenido")
    public String crearParaContenido(
            @RequestBody ComentarioRequestDTO solicitud,
            Authentication authentication
    ) {
        comentarioService.crearParaContenido(solicitud, authentication.getName());
        return "Comentario publicado.";
    }

    @GetMapping("/traer")
    public List<ComentarioResponseDTO> traerComentario(){
        return comentarioService.traerComentarios();
    }

    @GetMapping("/traer/{id}")
    public ComentarioResponseDTO traerComentarioById(@PathVariable Long id){
        return comentarioService.traerComentario(id);
    }

    @PostMapping("/crear")
    public String crearComentario(@RequestBody ComentarioRequestDTO solicitud, Authentication authentication){
        comentarioService.crearParaContenido(solicitud, authentication.getName());
        return "Comentario creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarComentario(@PathVariable Long id, Authentication authentication){
        comentarioService.eliminarComentario(id, authentication.getName(), esAdministrador(authentication));
        return "Comentario eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarComentario(
            @PathVariable Long id,
            @RequestBody ComentarioRequestDTO comentario,
            Authentication authentication
    ){
        comentarioService.editarComentario(
                id,
                comentario.getContenido(),
                authentication.getName(),
                esAdministrador(authentication)
        );
        return "Comentario editado con éxito";
    }

    private boolean esAdministrador(Authentication authentication) {
        return authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
    }
}
