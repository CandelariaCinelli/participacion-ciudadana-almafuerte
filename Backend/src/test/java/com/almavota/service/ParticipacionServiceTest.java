package com.almavota.service;

import com.almavota.dto.ParticipacionDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Debate;
import com.almavota.entity.Participacion;
import com.almavota.entity.ParticipacionDebate;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoEstado;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.ParticipacionDebateRepository;
import com.almavota.repository.ParticipacionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParticipacionServiceTest {
    @Mock private CiudadanoRepository ciudadanoRepository;
    @Mock private ParticipacionRepository participacionRepository;
    @Mock private ParticipacionDebateRepository participacionDebateRepository;
    @InjectMocks private ParticipacionService servicio;

    @Test
    void rechazaConsultarParticipacionesDeUnUsuarioInexistente() {
        when(ciudadanoRepository.findByEmail("fantasma@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.mias("fantasma@example.test"))
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void devuelveListaVaciaSiElCiudadanoNoParticipo() {
        Ciudadano ciudadano = ciudadano(7L, "ana@example.test");
        when(ciudadanoRepository.findByEmail("ana@example.test")).thenReturn(Optional.of(ciudadano));
        when(participacionRepository.findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(7L)).thenReturn(List.of());
        when(participacionDebateRepository.findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(7L)).thenReturn(List.of());

        assertThat(servicio.mias("ana@example.test")).isEmpty();
    }

    @Test
    void combinaPropuestasYDebatesOrdenadosDelMasRecienteAlMasAntiguo() {
        Ciudadano ciudadano = ciudadano(7L, "ana@example.test");
        when(ciudadanoRepository.findByEmail("ana@example.test")).thenReturn(Optional.of(ciudadano));
        Instant ayer = Instant.parse("2026-01-01T10:00:00Z");
        Instant hoy = Instant.parse("2026-01-02T10:00:00Z");
        when(participacionRepository.findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(7L))
                .thenReturn(List.of(participacionPropuesta(ayer)));
        when(participacionDebateRepository.findAllByCiudadano_IdUsuarioOrderByFechaParticipacionDesc(7L))
                .thenReturn(List.of(participacionDebate(hoy)));

        List<ParticipacionDTO> historial = servicio.mias("ana@example.test");

        assertThat(historial).hasSize(2);
        assertThat(historial.get(0).getTipoContenido()).isEqualTo(TipoContenido.DEBATE);
        assertThat(historial.get(0).getFechaParticipacion()).isEqualTo(hoy);
        assertThat(historial.get(1).getTipoContenido()).isEqualTo(TipoContenido.PROPUESTA);
        assertThat(historial.get(1).getTitulo()).isEqualTo("Propuesta participada");
    }

    @Test
    void elDtoDeParticipacionNoExponeLaOpcionElegida() {
        List<String> campos = List.of(ParticipacionDTO.class.getDeclaredFields()).stream()
                .map(Field::getName)
                .toList();

        assertThat(campos).doesNotContain("voto", "votoEmitido", "opcion");
    }

    private Ciudadano ciudadano(Long id, String email) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setIdUsuario(id);
        ciudadano.setEmail(email);
        return ciudadano;
    }

    private Participacion participacionPropuesta(Instant fecha) {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdPropuesta(12L);
        propuesta.setTitulo("Propuesta participada");
        propuesta.setCategoria(TipoCategoria.GENERAL);
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        Participacion participacion = new Participacion();
        participacion.setPropuesta(propuesta);
        participacion.setFechaParticipacion(fecha);
        return participacion;
    }

    private ParticipacionDebate participacionDebate(Instant fecha) {
        Debate debate = new Debate();
        debate.setIdDebate(19L);
        debate.setTitulo("Debate participado");
        debate.setEstado(TipoEstado.EN_PROGRESO);
        ParticipacionDebate participacion = new ParticipacionDebate();
        participacion.setDebate(debate);
        participacion.setFechaParticipacion(fecha);
        return participacion;
    }
}
