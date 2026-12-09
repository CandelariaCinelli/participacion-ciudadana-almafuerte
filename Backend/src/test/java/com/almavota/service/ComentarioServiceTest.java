package com.almavota.service;

import com.almavota.entity.Ciudadano;
import com.almavota.entity.Comentario;
import com.almavota.enums.TipoContenido;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.ComentarioRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComentarioServiceTest {
    @Mock private ComentarioRepository comentarioRepository;
    @Mock private CiudadanoRepository ciudadanoRepository;
    @Mock private PropuestaRepository propuestaRepository;
    @Mock private DebateRepository debateRepository;
    @InjectMocks private ComentarioService servicio;

    @Test
    void creaComentarioConLaIdentidadAutenticadaYNoLaRecibidaEnElCuerpo() {
        Ciudadano autenticado = ciudadano(7L, "autor@example.test");
        Ciudadano suplantado = ciudadano(8L, "otra-persona@example.test");
        Comentario solicitud = comentario("  Aporte ciudadano  ", suplantado);
        solicitud.setTipoContenido(TipoContenido.PROPUESTA);
        solicitud.setIdContenido(12L);

        when(ciudadanoRepository.findByEmail(autenticado.getEmail())).thenReturn(Optional.of(autenticado));
        when(propuestaRepository.existsById(12L)).thenReturn(true);

        servicio.crearComentario(solicitud, autenticado.getEmail());

        ArgumentCaptor<Comentario> guardado = ArgumentCaptor.forClass(Comentario.class);
        verify(comentarioRepository).save(guardado.capture());
        assertThat(guardado.getValue().getCiudadano()).isSameAs(autenticado);
        assertThat(guardado.getValue().getContenido()).isEqualTo("Aporte ciudadano");
        assertThat(guardado.getValue().getFecha()).isNotNull();
    }

    @Test
    void rechazaEdicionDeComentarioAjeno() {
        Comentario existente = comentario("Original", ciudadano(9L, "dueno@example.test"));
        when(comentarioRepository.findById(21L)).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> servicio.editarComentario(
                21L, "Texto alterado", "atacante@example.test", false))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void permiteAlAutorEditarSinCambiarLaIdentidadNiLaFechaOriginal() {
        Date fechaOriginal = new Date(1_700_000_000_000L);
        Comentario existente = comentario("Original", ciudadano(9L, "dueno@example.test"));
        existente.setFecha(fechaOriginal);
        when(comentarioRepository.findById(21L)).thenReturn(Optional.of(existente));

        servicio.editarComentario(21L, "  Actualizado  ", "dueno@example.test", false);

        assertThat(existente.getContenido()).isEqualTo("Actualizado");
        assertThat(existente.getCiudadano().getEmail()).isEqualTo("dueno@example.test");
        assertThat(existente.getFecha()).isEqualTo(fechaOriginal);
        verify(comentarioRepository).save(existente);
    }

    @Test
    void permiteAlAdministradorEliminarComentarioAjeno() {
        Comentario existente = comentario("Original", ciudadano(9L, "dueno@example.test"));
        when(comentarioRepository.findById(21L)).thenReturn(Optional.of(existente));

        servicio.eliminarComentario(21L, "admin@example.test", true);

        verify(comentarioRepository).delete(existente);
    }

    @Test
    void devuelve404CuandoNoExisteElComentario() {
        when(comentarioRepository.findById(21L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.eliminarComentario(21L, "dueno@example.test", false))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(fallo -> ((ResponseStatusException) fallo).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    private static Ciudadano ciudadano(Long id, String email) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setIdUsuario(id);
        ciudadano.setEmail(email);
        return ciudadano;
    }

    private static Comentario comentario(String contenido, Ciudadano ciudadano) {
        Comentario comentario = new Comentario();
        comentario.setContenido(contenido);
        comentario.setCiudadano(ciudadano);
        return comentario;
    }
}
