package com.almavota.controller;

import com.almavota.dto.ResultadoDTO;
import com.almavota.dto.ConsistenciaVotacionDTO;
import com.almavota.dto.ResumenVerificacionesDTO;
import com.almavota.service.ResultadoService;
import com.almavota.service.CiudadanoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/resultados")
public class ResultadoController {
    private final ResultadoService resultadoService;
    private final CiudadanoService ciudadanoService;

    public ResultadoController(ResultadoService resultadoService, CiudadanoService ciudadanoService) {
        this.resultadoService = resultadoService;
        this.ciudadanoService = ciudadanoService;
    }

    @GetMapping("/auditor/verificaciones")
    public ResumenVerificacionesDTO resumenVerificaciones() {
        return ciudadanoService.resumenVerificaciones();
    }

    @GetMapping("/propuestas/{id}")
    public ResultadoDTO obtenerResultadosPropuesta(@PathVariable Long id){
        return resultadoService
                .obtenerResultadosPropuesta(id);
    }

    @GetMapping("/debates/{id}")
    public ResultadoDTO obtenerResultadosDebate(
            @PathVariable Long id){

        return resultadoService
                .obtenerResultadosDebate(id);
    }

    @GetMapping("/auditor/propuestas/{id}")
    public ResultadoDTO obtenerAuditorPropuesta(@PathVariable Long id){
        return resultadoService
                .obtenerAuditorPropuesta(id);
    }

    @GetMapping("/auditor/propuestas/{id}/consistencia")
    public ConsistenciaVotacionDTO consistenciaPropuesta(@PathVariable Long id) {
        return resultadoService.obtenerConsistenciaPropuesta(id);
    }

    @GetMapping("/auditor/debates/{id}/consistencia")
    public ConsistenciaVotacionDTO consistenciaDebate(@PathVariable Long id) {
        return resultadoService.obtenerConsistenciaDebate(id);
    }

    @GetMapping("/auditor/debates/{id}")
    public ResultadoDTO obtenerAuditorDebate(@PathVariable Long id){
        return resultadoService
                .obtenerAuditorDebate(id);
    }
}
