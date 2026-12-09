package com.almavota.controller;

import com.almavota.AlmaVotaApplication;
import com.almavota.entity.Administrador;
import com.almavota.entity.Auditor;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Comentario;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.ComentarioRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest(classes = AlmaVotaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ComentarioAuthorizationIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CiudadanoRepository ciudadanoRepository;
    @Autowired private PropuestaRepository propuestaRepository;
    @Autowired private ComentarioRepository comentarioRepository;

    private Ciudadano autor;
    private Ciudadano otroCiudadano;
    private Administrador administrador;
    private Auditor auditor;
    private Propuesta propuesta;
    private String tokenAutor;
    private String tokenOtroCiudadano;
    private String tokenAdministrador;
    private String tokenAuditor;

    @BeforeEach
    void prepararDatos() {
        String sufijo = UUID.randomUUID().toString();
        autor = crearCiudadano("autor-" + sufijo + "@example.test", "1" + sufijo.substring(0, 7));
        otroCiudadano = crearCiudadano("otro-" + sufijo + "@example.test", "2" + sufijo.substring(0, 7));

        administrador = new Administrador();
        administrador.setNombre("Admin integración");
        administrador.setEmail("admin-" + sufijo + "@example.test");
        administrador.setPassword("hash");
        administrador.setRol(TipoRol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(administrador);

        auditor = new Auditor();
        auditor.setNombre("Auditor integración");
        auditor.setEmail("auditor-" + sufijo + "@example.test");
        auditor.setPassword("hash");
        auditor.setRol(TipoRol.AUDITOR);
        usuarioRepository.saveAndFlush(auditor);

        tokenAutor = jwtService.generarToken(autor.getEmail(), TipoRol.CIUDADANO);
        tokenOtroCiudadano = jwtService.generarToken(otroCiudadano.getEmail(), TipoRol.CIUDADANO);
        tokenAdministrador = jwtService.generarToken(administrador.getEmail(), TipoRol.ADMINISTRADOR);
        tokenAuditor = jwtService.generarToken(auditor.getEmail(), TipoRol.AUDITOR);

        propuesta = new Propuesta();
        propuesta.setTitulo("Propuesta de comentarios");
        propuesta.setDescripcion("Consulta aislada de integración");
        propuesta.setFechaCreacion(LocalDate.now());
        propuesta.setEstado(TipoEstado.EN_PROGRESO);
        propuesta.setCategoria(TipoCategoria.GENERAL);
        propuesta = propuestaRepository.saveAndFlush(propuesta);
    }

    @Test
    void ciudadanoNoPuedeEditarComentarioAjeno() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto original");

        mockMvc.perform(put("/comentarios/editar/{id}", comentario.getId_comentario())
                        .header("Authorization", "Bearer " + tokenOtroCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Texto manipulado\"}"))
                .andExpect(status().isForbidden());

        assertThat(comentarioRepository.findById(comentario.getId_comentario()))
                .get()
                .extracting(Comentario::getContenido)
                .isEqualTo("Texto original");
    }

    @Test
    void autorPuedeEditarSuComentarioSinCambiarLaIdentidad() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto original");

        mockMvc.perform(put("/comentarios/editar/{id}", comentario.getId_comentario())
                        .header("Authorization", "Bearer " + tokenAutor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contenido": "Texto actualizado",
                                  "ciudadano": {"idUsuario": %d},
                                  "idContenido": 999999
                                }
                                """.formatted(otroCiudadano.getIdUsuario())))
                .andExpect(status().isOk());

        Comentario actualizado = comentarioRepository.findById(comentario.getId_comentario()).orElseThrow();
        assertThat(actualizado.getContenido()).isEqualTo("Texto actualizado");
        assertThat(actualizado.getCiudadano().getEmail()).isEqualTo(autor.getEmail());
        assertThat(actualizado.getIdContenido()).isEqualTo(propuesta.getIdPropuesta());
    }

    @Test
    void administradorPuedeEliminarComentarioDeModeracion() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto a moderar");

        mockMvc.perform(delete("/comentarios/eliminar/{id}", comentario.getId_comentario())
                        .header("Authorization", "Bearer " + tokenAdministrador))
                .andExpect(status().isOk());

        assertThat(comentarioRepository.existsById(comentario.getId_comentario())).isFalse();
    }

    @Test
    void autorPuedeEliminarSuComentario() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto propio");

        mockMvc.perform(delete("/comentarios/eliminar/{id}", comentario.getId_comentario())
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isOk());

        assertThat(comentarioRepository.existsById(comentario.getId_comentario())).isFalse();
    }

    @Test
    void ciudadanoNoPuedeEliminarComentarioAjeno() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto de otra persona");

        mockMvc.perform(delete("/comentarios/eliminar/{id}", comentario.getId_comentario())
                        .header("Authorization", "Bearer " + tokenOtroCiudadano))
                .andExpect(status().isForbidden());

        assertThat(comentarioRepository.existsById(comentario.getId_comentario())).isTrue();
    }

    @Test
    void visitanteNoPuedeEliminarComentarios() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto de una persona");

        mockMvc.perform(delete("/comentarios/eliminar/{id}", comentario.getId_comentario()))
                .andExpect(status().isUnauthorized());

        assertThat(comentarioRepository.existsById(comentario.getId_comentario())).isTrue();
    }

    @Test
    void auditorNoPuedeModificarComentario() throws Exception {
        Comentario comentario = guardarComentario(autor, "Texto original");

        mockMvc.perform(delete("/comentarios/eliminar/{id}", comentario.getId_comentario())
                        .header("Authorization", "Bearer " + tokenAuditor))
                .andExpect(status().isForbidden());

        assertThat(comentarioRepository.existsById(comentario.getId_comentario())).isTrue();
    }

    @Test
    void resultadosAgregadosSonPublicosYLaTrazabilidadSigueRestringida() throws Exception {
        mockMvc.perform(get("/resultados/propuestas/{id}", propuesta.getIdPropuesta()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVotos").value(0))
                .andExpect(jsonPath("$.resultados[0].cantidadVotos").value(0));

        mockMvc.perform(get("/resultados/auditor/propuestas/{id}", propuesta.getIdPropuesta()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/resultados/auditor/propuestas/{id}", propuesta.getIdPropuesta())
                        .header("Authorization", "Bearer " + tokenAutor))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearComentarioIgnoraElAutorManipuladoEnElCuerpo() throws Exception {
        mockMvc.perform(post("/comentarios/crear")
                        .header("Authorization", "Bearer " + tokenAutor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "contenido": "Comentario autenticado",
                                  "tipoContenido": "PROPUESTA",
                                  "idContenido": %d,
                                  "ciudadano": {"idUsuario": %d}
                                }
                                """.formatted(propuesta.getIdPropuesta(), otroCiudadano.getIdUsuario())))
                .andExpect(status().isOk());

        Comentario guardado = comentarioRepository
                .findAllByTipoContenidoAndIdContenidoOrderByFechaDesc(
                        TipoContenido.PROPUESTA,
                        propuesta.getIdPropuesta())
                .getFirst();
        assertThat(guardado.getCiudadano().getEmail()).isEqualTo(autor.getEmail());
    }

    @Test
    void comentarioInexistenteDevuelve404() throws Exception {
        mockMvc.perform(delete("/comentarios/eliminar/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + tokenAdministrador))
                .andExpect(status().isNotFound());
    }

    private Ciudadano crearCiudadano(String email, String dni) {
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano integración");
        ciudadano.setEmail(email);
        ciudadano.setDni(dni);
        ciudadano.setPassword("hash");
        ciudadano.setRol(TipoRol.CIUDADANO);
        return ciudadanoRepository.saveAndFlush(ciudadano);
    }

    private Comentario guardarComentario(Ciudadano ciudadano, String contenido) {
        Comentario comentario = new Comentario();
        comentario.setContenido(contenido);
        comentario.setFecha(new java.util.Date());
        comentario.setTipoContenido(TipoContenido.PROPUESTA);
        comentario.setIdContenido(propuesta.getIdPropuesta());
        comentario.setCiudadano(ciudadano);
        return comentarioRepository.saveAndFlush(comentario);
    }
}
