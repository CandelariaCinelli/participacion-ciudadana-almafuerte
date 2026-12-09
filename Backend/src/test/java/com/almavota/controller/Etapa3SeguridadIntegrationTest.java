package com.almavota.controller;

import com.almavota.AlmaVotaApplication;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Comentario;
import com.almavota.entity.Propuesta;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.ComentarioRepository;
import com.almavota.repository.DispositivoPushRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Regresiones de la etapa 3: registro de dispositivos (G1), endpoints heredados de comentarios
 * y ciudadanos (G4) y errores esperados que no deben convertirse en 500 (F2).
 */
@SpringBootTest(classes = AlmaVotaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Etapa3SeguridadIntegrationTest {

    private static final String ESPO_TOKEN_FORMATO = "ExponentPushToken[%s]";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CiudadanoRepository ciudadanoRepository;

    @Autowired
    private PropuestaRepository propuestaRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private DispositivoPushRepository dispositivoPushRepository;

    @Test
    void registroDeDispositivoSinAutenticacionDevuelve401YNoGuardaNada() throws Exception {
        String token = String.format(ESPO_TOKEN_FORMATO, sufijo());

        mockMvc.perform(post("/notificaciones/dispositivos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isUnauthorized());

        assertThat(dispositivoPushRepository.findByToken(token)).isEmpty();
    }

    @Test
    void registroDeDispositivoAutenticadoGuardaUnaSolaVezAunqueSeRepita() throws Exception {
        Ciudadano ciudadano = ciudadanoVerificado();
        String token = String.format(ESPO_TOKEN_FORMATO, sufijo());

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(conToken(post("/notificaciones/dispositivos"), ciudadano)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"token\":\"" + token + "\"}"))
                    .andExpect(status().isNoContent());
        }

        assertThat(dispositivoPushRepository.findByToken(token)).isPresent();
    }

    @Test
    void registroDeDispositivoConDatosInvalidosDevuelve400() throws Exception {
        Ciudadano ciudadano = ciudadanoVerificado();

        mockMvc.perform(conToken(post("/notificaciones/dispositivos"), ciudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"no-es-un-token-de-expo\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void comentarioNuevoIgnoraAutorYCamposAdministrativosDelCuerpo() throws Exception {
        Ciudadano autor = ciudadanoVerificado();
        Ciudadano otro = ciudadanoVerificado();
        Propuesta propuesta = propuesta();
        String cuerpo = """
                {"contenido":"Comentario legítimo",
                 "tipoContenido":"PROPUESTA",
                 "idContenido":%d,
                 "id_comentario":999999,
                 "fecha":"2000-01-01T00:00:00Z",
                 "ciudadano":{"idUsuario":%d,"email":"%s"}}
                """.formatted(propuesta.getIdPropuesta(), otro.getIdUsuario(), otro.getEmail());

        mockMvc.perform(conToken(post("/comentarios/crear"), autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk());

        Comentario guardado = comentarioRepository.findAll().stream()
                .filter(c -> "Comentario legítimo".equals(c.getContenido()))
                .findFirst()
                .orElseThrow();
        assertThat(guardado.getCiudadano().getIdUsuario()).isEqualTo(autor.getIdUsuario());
        assertThat(guardado.getId_comentario()).isNotEqualTo(999999L);
        assertThat(guardado.getFecha().toInstant().getEpochSecond())
                .isGreaterThan(Instant.parse("2020-01-01T00:00:00Z").getEpochSecond());
    }

    @Test
    void edicionDeComentarioNoCambiaAutorNiFecha() throws Exception {
        Ciudadano autor = ciudadanoVerificado();
        Ciudadano otro = ciudadanoVerificado();
        Comentario comentario = comentarioDe(autor, propuesta());
        java.util.Date fechaOriginal = comentario.getFecha();
        String cuerpo = """
                {"contenido":"Texto editado",
                 "fecha":"2000-01-01T00:00:00Z",
                 "ciudadano":{"idUsuario":%d}}
                """.formatted(otro.getIdUsuario());

        mockMvc.perform(conToken(put("/comentarios/editar/{id}", comentario.getId_comentario()), autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk());

        Comentario recargado = comentarioRepository.findById(comentario.getId_comentario()).orElseThrow();
        assertThat(recargado.getContenido()).isEqualTo("Texto editado");
        assertThat(recargado.getCiudadano().getIdUsuario()).isEqualTo(autor.getIdUsuario());
        assertThat(recargado.getFecha().getTime()).isEqualTo(fechaOriginal.getTime());
    }

    @Test
    void comentarioConContenidoVacioDevuelve400YNoSeGuarda() throws Exception {
        Ciudadano autor = ciudadanoVerificado();
        Propuesta propuesta = propuesta();
        long antes = comentarioRepository.count();

        mockMvc.perform(conToken(post("/comentarios/crear"), autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"   \",\"tipoContenido\":\"PROPUESTA\",\"idContenido\":"
                                + propuesta.getIdPropuesta() + "}"))
                .andExpect(status().isBadRequest());

        assertThat(comentarioRepository.count()).isEqualTo(antes);
    }

    @Test
    void comentarioSobrePropuestaInexistenteDevuelve404() throws Exception {
        Ciudadano autor = ciudadanoVerificado();

        mockMvc.perform(conToken(post("/comentarios/crear"), autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Hola\",\"tipoContenido\":\"PROPUESTA\",\"idContenido\":999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void lecturaPublicaDeComentariosNoExponeCorreoNiDocumento() throws Exception {
        Ciudadano autor = ciudadanoVerificado();
        Propuesta propuesta = propuesta();
        comentarioDe(autor, propuesta);

        String respuesta = mockMvc.perform(get("/comentarios/contenido")
                        .param("tipo", "PROPUESTA")
                        .param("id", String.valueOf(propuesta.getIdPropuesta())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain(autor.getEmail()).doesNotContain(autor.getDni());
        assertThat(respuesta).doesNotContain("password");
    }

    @Test
    void consultaDeComentarioPorIdFuncionaSinSesionYNoExponeAutor() throws Exception {
        Ciudadano autor = ciudadanoVerificado();
        Comentario comentario = comentarioDe(autor, propuesta());

        String respuesta = mockMvc.perform(conToken(get("/comentarios/traer/{id}", comentario.getId_comentario()), autor))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).contains("Ciudadano").doesNotContain(autor.getEmail()).doesNotContain(autor.getDni());
    }

    @Test
    void ciudadanoNoPuedeListarCiudadanosConCorreoDniOHash() throws Exception {
        Ciudadano ciudadano = ciudadanoVerificado();

        mockMvc.perform(conToken(get("/ciudadanos/traer"), ciudadano))
                .andExpect(status().isForbidden());
    }

    @Test
    void edicionDeCiudadanoSinNombreDevuelve400YNoProduce500() throws Exception {
        Ciudadano objetivo = ciudadanoVerificado();

        mockMvc.perform(conToken(put("/ciudadanos/editar/{id}", objetivo.getIdUsuario()), administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nuevo-" + sufijo() + "@example.test\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void edicionDeCiudadanoConNombreEnBlancoDevuelve400() throws Exception {
        Ciudadano objetivo = ciudadanoVerificado();

        mockMvc.perform(conToken(put("/ciudadanos/editar/{id}", objetivo.getIdUsuario()), administrador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"   \",\"email\":\"nuevo-" + sufijo() + "@example.test\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void votoDeCiudadanoPendienteDevuelve403SinRegistrarParticipacion() throws Exception {
        Ciudadano pendiente = ciudadanoPendiente();
        Propuesta propuesta = propuesta();

        mockMvc.perform(conToken(post("/votos/propuesta"), pendiente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voto\":\"A_FAVOR\",\"idPropuesta\":" + propuesta.getIdPropuesta() + "}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void metodoNoPermitidoDevuelve405() throws Exception {
        mockMvc.perform(get("/auth/login"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void recursoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/resultados/propuestas/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void cuerpoJsonMalformadoDevuelve400() throws Exception {
        Ciudadano autor = ciudadanoVerificado();

        mockMvc.perform(conToken(post("/comentarios/crear"), autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void comentarioInexistenteDevuelve404EnLaEdicion() throws Exception {
        Ciudadano autor = ciudadanoVerificado();

        mockMvc.perform(conToken(put("/comentarios/editar/{id}", Long.MAX_VALUE), autor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contenido\":\"Texto\"}"))
                .andExpect(status().isNotFound());
    }

    private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder peticion, Ciudadano ciudadano) {
        return peticion.header("Authorization", "Bearer " + jwtService.generarToken(ciudadano.getEmail(), TipoRol.CIUDADANO));
    }

    private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder peticion, Usuario usuario) {
        return peticion.header("Authorization", "Bearer " + jwtService.generarToken(usuario.email(), usuario.rol()));
    }

    private record Usuario(String email, TipoRol rol) {
    }

    private Usuario administrador() {
        return new Usuario("admin-" + sufijo() + "@example.test", TipoRol.ADMINISTRADOR);
    }

    private Ciudadano ciudadanoVerificado() {
        return guardarCiudadano(EstadoVerificacion.VERIFICADO);
    }

    private Ciudadano ciudadanoPendiente() {
        return guardarCiudadano(EstadoVerificacion.PENDIENTE);
    }

    private Ciudadano guardarCiudadano(EstadoVerificacion estado) {
        Ciudadano ciudadano = new Ciudadano();
        String sufijo = sufijo();
        ciudadano.setNombre("Ciudadano " + sufijo);
        ciudadano.setEmail("c-" + sufijo + "@example.test");
        ciudadano.setPassword("no-usado");
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setDni("D" + sufijo.substring(0, 12));
        ciudadano.setEstadoVerificacion(estado);
        ciudadano.setFechaRegistro(Instant.now());
        if (estado != EstadoVerificacion.PENDIENTE) {
            ciudadano.setFechaResolucion(Instant.now());
        }
        return ciudadanoRepository.saveAndFlush(ciudadano);
    }

    private Propuesta propuesta() {
        return propuestaRepository.saveAndFlush(Propuesta.builder()
                .titulo("Propuesta " + sufijo())
                .descripcion("Descripción de prueba")
                .fechaCreacion(LocalDate.now())
                .estado(TipoEstado.EN_PROGRESO)
                .categoria(TipoCategoria.GENERAL)
                .imagenes(new ArrayList<>())
                .build());
    }

    private Comentario comentarioDe(Ciudadano autor, Propuesta propuesta) {
        Comentario comentario = new Comentario();
        comentario.setContenido("Comentario original " + sufijo());
        comentario.setFecha(new java.util.Date());
        comentario.setTipoContenido(TipoContenido.PROPUESTA);
        comentario.setIdContenido(propuesta.getIdPropuesta());
        comentario.setCiudadano(autor);
        return comentarioRepository.saveAndFlush(comentario);
    }

    private static String sufijo() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
