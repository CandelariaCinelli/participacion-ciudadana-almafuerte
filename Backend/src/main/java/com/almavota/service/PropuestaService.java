package com.almavota.service;

import com.almavota.dto.PropuestaRequestDTO;
import com.almavota.dto.PropuestaResponseDTO;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoEstado;
import com.almavota.repository.PropuestaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PropuestaService {
    @Autowired
    private PropuestaRepository propuestaRepo;
    //Traer todas las propuestas usando ResponseDTO
    public List<PropuestaResponseDTO> traerPropuestas() {

        List<Propuesta> propuestas = propuestaRepo.findAll();

        return propuestas.stream().map(propuesta -> {

            PropuestaResponseDTO dto = new PropuestaResponseDTO();

            dto.setId_propuesta(propuesta.getIdPropuesta());
            dto.setTitulo(propuesta.getTitulo());
            dto.setDescripcion(propuesta.getDescripcion());
            dto.setFechaCreacion(propuesta.getFechaCreacion());
            dto.setEstado(propuesta.getEstado());

            return dto;

        }).toList();
    }
    //Buscar una propuesta por ID
    public Propuesta traerPropuesta(Long id) {
        return propuestaRepo.findById(id).orElse(null);
    }
    //Eliminar propuesta
    public void eliminarPropuesta(Long id) {
        propuestaRepo.deleteById(id);
    }
    //Editar propuesta
    public void editarPropuesta(Long id, Propuesta propuesta) {

        Propuesta prop = this.traerPropuesta(id);
        if(prop != null){

            prop.setTitulo(propuesta.getTitulo());
            prop.setDescripcion(propuesta.getDescripcion());
            prop.setFechaCreacion(propuesta.getFechaCreacion());
            prop.setEstado(propuesta.getEstado());

            propuestaRepo.save(prop);
        }
    }
    //Cambiar estado de propuesta
    public void cambiarEstado(Long id, TipoEstado estado) {

        Propuesta prop = this.traerPropuesta(id);

        if(prop != null) {
            prop.setEstado(estado);
            propuestaRepo.save(prop);
        }
    }

    public void crearPropuesta(PropuestaRequestDTO propuestaDTO) {
        Propuesta propuesta = new Propuesta();

        propuesta.setTitulo(propuestaDTO.getTitulo());
        propuesta.setDescripcion(propuestaDTO.getDescripcion());
        propuesta.setFechaCreacion(propuestaDTO.getFechaCreacion());
        propuesta.setEstado(propuestaDTO.getEstado());

        propuestaRepo.save(propuesta);
    }
}
