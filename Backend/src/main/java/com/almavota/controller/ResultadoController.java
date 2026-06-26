package com.almavota.controller;

import com.almavota.dto.ResultadoAuditorDTO;
import com.almavota.dto.ResultadoDTO;
import com.almavota.service.ResultadoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/resultados")
public class ResultadoController {
    @Autowired
    private ResultadoService resultadoService;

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
    public List<ResultadoAuditorDTO> obtenerAuditorPropuesta(@PathVariable Long id){
        return resultadoService
                .obtenerAuditorPropuesta(id);
    }

    @GetMapping("/auditor/debates/{id}")
    public List<ResultadoAuditorDTO> obtenerAuditorDebate(@PathVariable Long id){
        return resultadoService
                .obtenerAuditorDebate(id);
    }
}
