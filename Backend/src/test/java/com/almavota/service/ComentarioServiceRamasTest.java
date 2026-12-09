package com.almavota.service;

import com.almavota.dto.ComentarioRequestDTO;
import com.almavota.dto.ComentarioResponseDTO;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Comentario;
import com.almavota.enums.TipoContenido;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.ComentarioRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.PropuestaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComentarioServiceRamasTest {

    private static final String EMAIL = "autora@example.test";
    private static final String OTRO_EMAIL = "otra@example.test";

    @Mock private ComentarioRepository comentarioRepository;
    @Mock private CiudadanoRepository ciudadanoRepository;
    @Mock private PropuestaRepository propuestaRepository;
    @Mock private DebateRepository debateRepository;

    private ComentarioService servicio;

    @BeforeEach
    void crearServicio() {
        servicio = new ComentarioService(comentarioRepository, ciudadanoRepository, propuestaRepository, debateRepository);
    }

    @Test
    void creacionValidaGuardaElComentarioConLaIdentidadAutenticada() {
        Ciudadano autora = ciudadano(1L);
        when(propuestaRepository.existsById(7L)).thenReturn(true);
        when(ciudadanoRepository.findByEmail(EMAIL)).thenReturn(Optional.of(autora));

        servicio.crearParaContenido(solicitud("  Aporte  ", TipoContenido.PROPUESTA, 7L), EMAIL);

        verify(comentarioRepository).save(org.mockito.ArgumentMatchers.argThat(c ->
                "Aporte".equals(c.getContenido())
                        && c.getCiudadano() == autora
                        && c.getIdContenido() == 7L
                        && c.getFecha() != null));
    }

    @Test
    void contenidoVacioOSoloEspaciosDevuelve400SinGuardar() {
        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud("   ", TipoContenido.PROPUESTA, 7L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void contenidoNuloDevuelve400SinGuardar() {
        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud(null, TipoContenido.PROPUESTA, 7L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void contenidoDeMasDeDosMilCaracteresDevuelve400() {
        assertThatThrownBy(() -> servicio.crearParaContenido(
                solicitud("x".repeat(2001), TipoContenido.PROPUESTA, 7L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void contenidoDeDosMilCaracteresExactosEsAceptado() {
        when(propuestaRepository.existsById(7L)).thenReturn(true);
        when(ciudadanoRepository.findByEmail(EMAIL)).thenReturn(Optional.of(ciudadano(1L)));

        servicio.crearParaContenido(solicitud("x".repeat(2000), TipoContenido.PROPUESTA, 7L), EMAIL);

        verify(comentarioRepository).save(any());
    }

    @Test
    void tipoDeContenidoNuloDevuelve400() {
        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud("Hola", null, 7L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void idDeContenidoNoPositivoDevuelve400() {
        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud("Hola", TipoContenido.DEBATE, 0L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void autorInexistenteDevuelve403SinGuardar() {
        when(propuestaRepository.existsById(7L)).thenReturn(true);
        when(ciudadanoRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud("Hola", TipoContenido.PROPUESTA, 7L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void propuestaInexistenteDevuelve404SinGuardar() {
        when(propuestaRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud("Hola", TipoContenido.PROPUESTA, 99L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void debateInexistenteDevuelve404SinConsultarPropuestas() {
        when(debateRepository.existsById(55L)).thenReturn(false);

        assertThatThrownBy(() -> servicio.crearParaContenido(solicitud("Hola", TipoContenido.DEBATE, 55L), EMAIL))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(propuestaRepository, never()).existsById(anyLong());
    }

    @Test
    void eliminarComentarioAjenoSinSerAdministradorDevuelve403() {
        Comentario ajeno = comentario(ciudadanoCon(2L, OTRO_EMAIL));
        when(comentarioRepository.findById(10L)).thenReturn(Optional.of(ajeno));

        assertThatThrownBy(() -> servicio.eliminarComentario(10L, EMAIL, false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(comentarioRepository, never()).delete(any());
    }

    @Test
    void eliminarComentarioPropioEsAutorizado() {
        Ciudadano autora = ciudadano(1L);
        Comentario propio = comentario(autora);
        when(comentarioRepository.findById(10L)).thenReturn(Optional.of(propio));

        servicio.eliminarComentario(10L, EMAIL, false);

        verify(comentarioRepository).delete(propio);
    }

    @Test
    void comentarioSinAutorNoPuedeSerEditadoPorCiudadanos() {
        Comentario huerfano = comentario(null);
        when(comentarioRepository.findById(10L)).thenReturn(Optional.of(huerfano));

        assertThatThrownBy(() -> servicio.editarComentario(10L, "Nuevo texto", EMAIL, false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void edicionConContenidoVacioDevuelve400SinGuardar() {
        Comentario propio = comentario(ciudadano(1L));
        when(comentarioRepository.findById(10L)).thenReturn(Optional.of(propio));

        assertThatThrownBy(() -> servicio.editarComentario(10L, "  ", EMAIL, false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(comentarioRepository, never()).save(any());
    }

    @Test
    void moderacionAdministrativaEditaComentarioAjeno() {
        Comentario ajeno = comentario(ciudadanoCon(2L, OTRO_EMAIL));
        when(comentarioRepository.findById(10L)).thenReturn(Optional.of(ajeno));

        servicio.editarComentario(10L, "Texto moderado", "admin@example.test", true);

        verify(comentarioRepository).save(ajeno);
    }

    @Test
    void edicionDeComentarioInexistenteDevuelve404() {
        when(comentarioRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.editarComentario(10L, "Texto", EMAIL, false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void listadoPorContenidoConIdentificadorInvalidoDevuelve400() {
        assertThatThrownBy(() -> servicio.listarPorContenido(TipoContenido.PROPUESTA, 0L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void respuestaPublicaUsaNombreDeAutorYNoExponeCorreoNiDocumento() {
        Ciudadano autora = ciudadano(1L);
        autora.setDni("30111222");
        when(comentarioRepository.findAllByTipoContenidoAndIdContenidoOrderByFechaDesc(TipoContenido.PROPUESTA, 7L))
                .thenReturn(List.of(comentario(autora), comentario(null)));

        List<ComentarioResponseDTO> respuesta = servicio.listarPorContenido(TipoContenido.PROPUESTA, 7L);

        assertThat(respuesta).extracting(ComentarioResponseDTO::getNombreAutor)
                .containsExactly("Ciudadana de prueba", "Ciudadano");
        assertThat(respuesta.toString()).doesNotContain(EMAIL).doesNotContain("30111222");
    }

    @Test
    void consultaDeComentarioInexistenteDevuelveNulo() {
        when(comentarioRepository.findById(anyLong())).thenReturn(Optional.empty());

        assertThat(servicio.traerComentario(404L)).isNull();
    }

    private static ComentarioRequestDTO solicitud(String contenido, TipoContenido tipo, Long idContenido) {
        ComentarioRequestDTO dto = new ComentarioRequestDTO();
        dto.setContenido(contenido);
        dto.setTipoContenido(tipo);
        dto.setIdContenido(idContenido);
        return dto;
    }

    private static Ciudadano ciudadano(Long id) {
        return ciudadanoCon(id, EMAIL);
    }

    private static Ciudadano ciudadanoCon(Long id, String email) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setIdUsuario(id);
        ciudadano.setEmail(email);
        ciudadano.setNombre("Ciudadana de prueba");
        return ciudadano;
    }

    private static Comentario comentario(Ciudadano autor) {
        Comentario comentario = new Comentario();
        comentario.setId_comentario(10L);
        comentario.setContenido("Comentario");
        comentario.setTipoContenido(TipoContenido.PROPUESTA);
        comentario.setIdContenido(7L);
        comentario.setCiudadano(autor);
        return comentario;
    }
}
