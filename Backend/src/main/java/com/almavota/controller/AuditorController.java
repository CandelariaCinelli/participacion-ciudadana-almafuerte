package com.almavota.controller;

import com.almavota.dto.DatosCuentaDTO;
import com.almavota.entity.Auditor;
import com.almavota.service.AuditorService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/auditores")
public class AuditorController {

    private final AuditorService auditorService;

    public AuditorController(AuditorService auditorService) {
        this.auditorService = auditorService;
    }

    @GetMapping("/traer")
    public List<Auditor> traerAuditores(){
       return auditorService.traerAuditores();
    }

    @GetMapping("/traer/{id}")
    public Auditor traerAuditorById(@PathVariable Long id){
        return auditorService.traerAuditor(id);
    }

    @PostMapping("/crear")
    public String crearAuditor(@RequestBody DatosCuentaDTO datos){
        auditorService.crearAuditor(datos);
        return "Auditor creado con éxito";
    }

    @DeleteMapping("/eliminar/{id}")
    public String eliminarAuditor(@PathVariable Long id){
        auditorService.eliminarAuditor(id);
        return "Auditor eliminado con éxito";
    }

    @PutMapping("/editar/{id}")
    public String editarAuditor(@PathVariable Long id, @RequestBody DatosCuentaDTO datos){
        auditorService.editarAuditor(id, datos);
        return "Auditor editado con éxito";
    }
}
