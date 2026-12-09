package com.almavota.controller;

import com.almavota.dto.PropuestaAdjuntoResponseDTO;
import com.almavota.dto.HistorialPropuestaDTO;
import com.almavota.dto.PropuestaRequestDTO;
import com.almavota.dto.PropuestaResponseDTO;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoEstado;
import com.almavota.service.PropuestaService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/propuestas")
public class PropuestaController {

    private final PropuestaService propuestaService;

    public PropuestaController(PropuestaService propuestaService) {
        this.propuestaService = propuestaService;
    }

    @GetMapping("/traer")
    public List<PropuestaResponseDTO> traerPropuestas(){
        return propuestaService.traerPropuestas();
    }

    @GetMapping("/traer/{id}")
    public PropuestaResponseDTO traerPropuestaById(@PathVariable Long id){
        return propuestaService.traerPropuesta(id);
    }

    @GetMapping("/{id}/historial")
    public List<HistorialPropuestaDTO> historial(@PathVariable Long id) {
        return propuestaService.historial(id);
    }

    @GetMapping("/{id}/adjuntos")
    public List<PropuestaAdjuntoResponseDTO> traerAdjuntos(@PathVariable Long id) {
        return propuestaService.listarAdjuntos(id);
    }

    @GetMapping("/{id}/adjuntos/{idAdjunto}")
    public ResponseEntity<Resource> descargarAdjunto(
            @PathVariable Long id,
            @PathVariable Long idAdjunto
    ) {
        var adjunto = propuestaService.obtenerDescargaAdjunto(id, idAdjunto);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(adjunto.tipoMime()))
                .contentLength(adjunto.tamanoBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(adjunto.nombreArchivo(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .body(adjunto.recurso());
    }
    
    @PostMapping(value = "/crear", consumes = MediaType.APPLICATION_JSON_VALUE)
    public String crearPropuesta(
            @RequestBody PropuestaRequestDTO propuestaDTO,
            Authentication authentication
    ) {
        boolean esAdministrador = authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
        propuestaService.crearPropuesta(propuestaDTO, esAdministrador, List.of(), authentication.getName());
        return "Propuesta creada con éxito";
    }

    @PostMapping(value = "/crear", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String crearPropuestaConAdjuntos(
            //Recibe la propuesta en formato JSON y opcionalmente uno o más archivos adjuntos
            @RequestPart("propuesta") PropuestaRequestDTO propuestaDTO,
            //Recibe uno o más archivos enviados bajo el nombre "adjuntos" como una lista de MultipartFile
            //Recibe la autenticación del usuario que realiza la solicitud
            @RequestPart(value = "adjuntos", required = false) List<MultipartFile> adjuntos,
            Authentication authentication
    ) {
        boolean esAdministrador = authentication.getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
        propuestaService.crearPropuesta(propuestaDTO, esAdministrador, adjuntos, authentication.getName());
        return "Propuesta creada con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarPropuesta (@PathVariable Long id){
        propuestaService.eliminarPropuesta(id);
        return "Propuesta eliminada con éxito";
    }

    @PutMapping(value = "/editar/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public String editarPropuesta(
            @PathVariable Long id,
            @RequestBody Propuesta propuesta,
            Authentication authentication
    ){
        propuestaService.editarPropuesta(id, propuesta, authentication.getName());
        return "Propuesta editada con éxito";
    }

    @PutMapping(value = "/editar/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String editarPropuestaConAdjuntos(
            @PathVariable Long id,
            @RequestPart("propuesta") Propuesta propuesta,
            @RequestPart(value = "adjuntos", required = false) List<MultipartFile> adjuntos,
            Authentication authentication
    ) {
        propuestaService.editarPropuesta(id, propuesta, adjuntos, authentication.getName());
        return "Propuesta editada con éxito";
    }
    @PutMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam TipoEstado estado,
                                Authentication authentication){

        propuestaService.cambiarEstado(id, estado, authentication.getName());

        return "Estado actualizado correctamente";
    }
}
