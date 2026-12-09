package com.almavota.controller;

import com.almavota.AlmaVotaApplication;
import com.almavota.entity.Administrador;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Comentario;
import com.almavota.entity.Debate;
import com.almavota.entity.HistorialPropuesta;
import com.almavota.entity.Propuesta;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoContenido;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.repository.ComentarioRepository;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.DebateRepository;
import com.almavota.repository.HistorialPropuestaRepository;
import com.almavota.repository.ParticipacionRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas HTTP de seguridad y reglas de negocio sobre el contexto de Spring con H2 en memoria
 * (perfil test). No verifican comportamiento específico de PostgreSQL ni concurrencia real entre transacciones.
 */
@SpringBootTest(classes = AlmaVotaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Etapa2SeguridadIntegrationTest {
    private static final String CONTRASENA_VALIDA = "clave-segura-12";
    private static final String DNI_VALIDO = "30111222";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CiudadanoRepository ciudadanoRepository;
    @Autowired private PropuestaRepository propuestaRepository;
    @Autowired private HistorialPropuestaRepository historialPropuestaRepository;
    @Autowired private DebateRepository debateRepository;
    @Autowired private ParticipacionRepository participacionRepository;
    @Autowired private ComentarioRepository comentarioRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void registroConContrasenaDeOnceCaracteresDevuelve400YNoCreaLaCuenta() throws Exception {
        String correo = correoUnico();

        registrar(correo, "clave-corta", DNI_VALIDO)
                .andExpect(status().isBadRequest());

        assertThat(usuarioRepository.findByEmail(correo)).isEmpty();
    }

    @Test
    void registroConContrasenaMultibyteQueSuperaLos72BytesDevuelve400() throws Exception {
        String correo = correoUnico();

        registrar(correo, "ñ".repeat(37), DNI_VALIDO)
                .andExpect(status().isBadRequest());

        assertThat(usuarioRepository.findByEmail(correo)).isEmpty();
    }

    @Test
    void registroValidoGuardaLaContrasenaHasheadaYNoLaDevuelve() throws Exception {
        String correo = correoUnico();

        registrar(correo, CONTRASENA_VALIDA, DNI_VALIDO)
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("token")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(CONTRASENA_VALIDA))));

        Ciudadano guardado = (Ciudadano) usuarioRepository.findByEmail(correo).orElseThrow();
        assertThat(guardado.getPassword()).isNotEqualTo(CONTRASENA_VALIDA);
        assertThat(passwordEncoder.matches(CONTRASENA_VALIDA, guardado.getPassword())).isTrue();
        assertThat(guardado.getEstadoVerificacion()).isEqualTo(EstadoVerificacion.PENDIENTE);
    }

    @Test
    void registroConDniDeMasDeVeinteCaracteresDevuelve400EnVezDeErrorInterno() throws Exception {
        String correo = correoUnico();

        registrar(correo, CONTRASENA_VALIDA, "1".repeat(21))
                .andExpect(status().isBadRequest());

        assertThat(usuarioRepository.findByEmail(correo)).isEmpty();
    }

    @Test
    void registroDuplicadoDevuelve409SinCrearUnaSegundaCuenta() throws Exception {
        String correo = correoUnico();
        registrar(correo, CONTRASENA_VALIDA, DNI_VALIDO).andExpect(status().isOk());

        registrar(correo, CONTRASENA_VALIDA, "40222333").andExpect(status().isConflict());
    }

    @Test
    void loginCorrectoDevuelveToken() throws Exception {
        String correo = correoUnico();
        registrar(correo, CONTRASENA_VALIDA, DNI_VALIDO).andExpect(status().isOk());

        login(correo, CONTRASENA_VALIDA, ipUnica())
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("token")));
    }

    @Test
    void loginIncorrectoDevuelve401YTrasCincoFallosBloqueaLaCuentaAunqueLaClaveSeaCorrecta() throws Exception {
        String correo = correoUnico();
        registrar(correo, CONTRASENA_VALIDA, DNI_VALIDO).andExpect(status().isOk());
        String ip = ipUnica();

        for (int i = 0; i < 5; i++) {
            login(correo, "incorrecta-xx", ip).andExpect(status().isUnauthorized());
        }

        login(correo, CONTRASENA_VALIDA, ip).andExpect(status().isTooManyRequests());
    }

    @Test
    void usuarioInexistenteRecibeLaMismaRespuestaGenericaDeCredenciales() throws Exception {
        login(correoUnico(), CONTRASENA_VALIDA, ipUnica()).andExpect(status().isUnauthorized());
    }

    @Test
    void ciudadanoNoPuedeCrearCuentasAdministrativas() throws Exception {
        Ciudadano ciudadano = crearCiudadano(EstadoVerificacion.VERIFICADO);
        String correoNuevo = correoUnico();

        mockMvc.perform(post("/administradores/crear")
                        .header("Authorization", "Bearer " + token(ciudadano))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Intruso\",\"email\":\"" + correoNuevo
                                + "\",\"password\":\"" + CONTRASENA_VALIDA + "\"}"))
                .andExpect(status().isForbidden());

        assertThat(usuarioRepository.findByEmail(correoNuevo)).isEmpty();
    }

    @Test
    void ciudadanoNoPuedeModificarOtroCiudadanoNiSuRol() throws Exception {
        Ciudadano ciudadano = crearCiudadano(EstadoVerificacion.PENDIENTE);
        Ciudadano victima = crearCiudadano(EstadoVerificacion.PENDIENTE);

        mockMvc.perform(put("/ciudadanos/editar/{id}", victima.getIdUsuario())
                        .header("Authorization", "Bearer " + token(ciudadano))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Hackeada\",\"rol\":\"ADMINISTRADOR\",\"estadoVerificacion\":\"VERIFICADO\"}"))
                .andExpect(status().isForbidden());

        Ciudadano recargado = ciudadanoRepository.findById(victima.getIdUsuario()).orElseThrow();
        assertThat(recargado.getRol()).isEqualTo(TipoRol.CIUDADANO);
        assertThat(recargado.getEstadoVerificacion()).isEqualTo(EstadoVerificacion.PENDIENTE);
        assertThat(recargado.getNombre()).isNotEqualTo("Hackeada");
    }

    @Test
    void laEdicionAdministrativaIgnoraRolEstadoEIdentificadoresEnviadosEnElCuerpo() throws Exception {
        Administrador administrador = crearAdministrador();
        Ciudadano objetivo = crearCiudadano(EstadoVerificacion.PENDIENTE);
        String correoNuevo = correoUnico();

        mockMvc.perform(put("/ciudadanos/editar/{id}", objetivo.getIdUsuario())
                        .header("Authorization", "Bearer " + token(administrador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nombre actualizado\",\"email\":\"" + correoNuevo
                                + "\",\"rol\":\"ADMINISTRADOR\",\"estadoVerificacion\":\"VERIFICADO\","
                                + "\"idUsuario\":999999}"))
                .andExpect(status().isOk());

        Ciudadano recargado = ciudadanoRepository.findById(objetivo.getIdUsuario()).orElseThrow();
        assertThat(recargado.getNombre()).isEqualTo("Nombre actualizado");
        assertThat(recargado.getEmail()).isEqualTo(correoNuevo);
        assertThat(recargado.getRol()).isEqualTo(TipoRol.CIUDADANO);
        assertThat(recargado.getEstadoVerificacion()).isEqualTo(EstadoVerificacion.PENDIENTE);
    }

    @Test
    void administradorNoPuedeCrearUnaCuentaConContrasenaInvalida() throws Exception {
        Administrador administrador = crearAdministrador();

        mockMvc.perform(post("/administradores/crear")
                        .header("Authorization", "Bearer " + token(administrador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Nuevo\",\"email\":\"" + correoUnico()
                                + "\",\"password\":\"corta\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historialPublicoDePropuestaNoExponeNombreNiCorreoDelCiudadano() throws Exception {
        Ciudadano autor = crearCiudadano(EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = propuesta(TipoEstado.EN_PROGRESO);
        registrarHistorial(propuesta, autor, "CREACION");

        String cuerpo = mockMvc.perform(get("/propuestas/{id}/historial", propuesta.getIdPropuesta()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(cuerpo).contains("Ciudadanía").doesNotContain(autor.getNombre()).doesNotContain(autor.getEmail());
    }

    @Test
    void historialPublicoDeDebateNoExponeNombreNiCorreoDelCiudadano() throws Exception {
        Ciudadano autor = crearCiudadano(EstadoVerificacion.PENDIENTE);
        String titulo = "Debate ciudadano " + UUID.randomUUID();

        mockMvc.perform(post("/debates/crear")
                        .header("Authorization", "Bearer " + token(autor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"descripcion\":\"Descripción\"}"))
                .andExpect(status().isOk());
        Debate debate = debateRepository.findAll().stream()
                .filter(d -> titulo.equals(d.getTitulo())).findFirst().orElseThrow();

        String cuerpo = mockMvc.perform(get("/debates/{id}/historial", debate.getIdDebate()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(cuerpo).contains("Ciudadanía").doesNotContain(autor.getNombre()).doesNotContain(autor.getEmail());
    }

    @Test
    void ciudadanoNoVerificadoNoPuedeVotarYNoQuedaParticipacion() throws Exception {
        Ciudadano pendiente = crearCiudadano(EstadoVerificacion.PENDIENTE);
        Propuesta propuesta = propuesta(TipoEstado.EN_PROGRESO);

        votarPropuesta(pendiente, propuesta.getIdPropuesta(), "A_FAVOR")
                .andExpect(status().isForbidden());

        assertThat(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(
                pendiente.getIdUsuario(), propuesta.getIdPropuesta())).isFalse();
    }

    @Test
    void votoConOpcionNulaDevuelve400() throws Exception {
        Ciudadano verificado = crearCiudadano(EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = propuesta(TipoEstado.EN_PROGRESO);

        votarPropuesta(verificado, propuesta.getIdPropuesta(), null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void votoValidoSeRegistraUnaVezYElDuplicadoDevuelve409() throws Exception {
        Ciudadano verificado = crearCiudadano(EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = propuesta(TipoEstado.EN_PROGRESO);

        votarPropuesta(verificado, propuesta.getIdPropuesta(), "A_FAVOR").andExpect(status().isOk());
        votarPropuesta(verificado, propuesta.getIdPropuesta(), "EN_CONTRA").andExpect(status().isConflict());

        assertThat(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(
                verificado.getIdUsuario(), propuesta.getIdPropuesta())).isTrue();
    }

    @Test
    void votacionCerradaDevuelve423SinRegistrarVoto() throws Exception {
        Ciudadano verificado = crearCiudadano(EstadoVerificacion.VERIFICADO);
        Propuesta cerrada = propuesta(TipoEstado.TERMINADO);

        votarPropuesta(verificado, cerrada.getIdPropuesta(), "A_FAVOR").andExpect(status().isLocked());

        assertThat(participacionRepository.existsByCiudadano_IdUsuarioAndPropuesta_IdPropuesta(
                verificado.getIdUsuario(), cerrada.getIdPropuesta())).isFalse();
    }

    @Test
    void debateConVotosNoPuedeEditarContenidoNiEliminarse() throws Exception {
        Administrador administrador = crearAdministrador();
        Ciudadano verificado = crearCiudadano(EstadoVerificacion.VERIFICADO);
        String titulo = "Debate con votos " + UUID.randomUUID();
        mockMvc.perform(post("/debates/crear")
                        .header("Authorization", "Bearer " + token(administrador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"descripcion\":\"Descripción\",\"estado\":\"EN_PROGRESO\"}"))
                .andExpect(status().isOk());
        Debate debate = debateRepository.findAll().stream()
                .filter(d -> titulo.equals(d.getTitulo())).findFirst().orElseThrow();
        mockMvc.perform(post("/votos/debate")
                        .header("Authorization", "Bearer " + token(verificado))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idDebate\":" + debate.getIdDebate() + ",\"voto\":\"A_FAVOR\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/debates/editar/{id}", debate.getIdDebate())
                        .header("Authorization", "Bearer " + token(administrador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Título cambiado\",\"descripcion\":\"Descripción\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/debates/eliminar/{id}", debate.getIdDebate())
                        .header("Authorization", "Bearer " + token(administrador)))
                .andExpect(status().isConflict());

        assertThat(debateRepository.findById(debate.getIdDebate()))
                .get().extracting(Debate::getTitulo).isEqualTo(titulo);
    }

    @Test
    void registroDeTokenPushInvalidoDevuelve400YValidoDevuelve204() throws Exception {
        String bearer = "Bearer " + jwtService.generarToken("push-" + UUID.randomUUID() + "@example.test", TipoRol.CIUDADANO);

        mockMvc.perform(post("/notificaciones/dispositivos")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"no-es-un-token\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/notificaciones/dispositivos")
                        .header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"ExponentPushToken[prueba-" + UUID.randomUUID() + "]\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/notificaciones/dispositivos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"ExponentPushToken[anonimo-" + UUID.randomUUID() + "]\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void comentariosHeredadosNoExponenCorreoNiDocumentoDeLosAutores() throws Exception {
        Ciudadano autor = crearCiudadano(EstadoVerificacion.VERIFICADO);
        Propuesta propuesta = propuesta(TipoEstado.EN_PROGRESO);
        Comentario comentario = new Comentario();
        comentario.setContenido("Comentario de integración");
        comentario.setFecha(new Date());
        comentario.setTipoContenido(TipoContenido.PROPUESTA);
        comentario.setIdContenido(propuesta.getIdPropuesta());
        comentario.setCiudadano(autor);
        comentarioRepository.saveAndFlush(comentario);

        mockMvc.perform(get("/comentarios/traer")
                        .header("Authorization", "Bearer " + token(autor)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Comentario de integración")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(autor.getEmail()))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(autor.getDni()))));
    }

    private ResultActions registrar(String correo, String contrasena, String dni) throws Exception {
        return mockMvc.perform(post("/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Ana Ciudadana\",\"dni\":\"" + dni + "\",\"email\":\"" + correo
                        + "\",\"password\":\"" + contrasena + "\"}"));
    }

    private ResultActions login(String correo, String contrasena, String ip) throws Exception {
        return mockMvc.perform(post("/auth/login")
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + correo + "\",\"password\":\"" + contrasena + "\"}"));
    }

    private ResultActions votarPropuesta(Ciudadano ciudadano, Long idPropuesta, String voto) throws Exception {
        String opcion = voto == null ? "null" : "\"" + voto + "\"";
        return mockMvc.perform(post("/votos/propuesta")
                .header("Authorization", "Bearer " + token(ciudadano))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idPropuesta\":" + idPropuesta + ",\"voto\":" + opcion + "}"));
    }

    private Ciudadano crearCiudadano(EstadoVerificacion estado) {
        String sufijo = UUID.randomUUID().toString();
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano " + sufijo.substring(0, 8));
        ciudadano.setEmail(correoUnico());
        ciudadano.setDni("dni-" + sufijo.substring(0, 12));
        ciudadano.setPassword(passwordEncoder.encode(CONTRASENA_VALIDA));
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setEstadoVerificacion(estado);
        return ciudadanoRepository.saveAndFlush(ciudadano);
    }

    private Administrador crearAdministrador() {
        Administrador administrador = new Administrador();
        administrador.setNombre("Administrador integración");
        administrador.setEmail(correoUnico());
        administrador.setPassword(passwordEncoder.encode(CONTRASENA_VALIDA));
        administrador.setRol(TipoRol.ADMINISTRADOR);
        return usuarioRepository.saveAndFlush(administrador);
    }

    private Propuesta propuesta(TipoEstado estado) {
        Propuesta propuesta = new Propuesta();
        propuesta.setTitulo("Propuesta de integración");
        propuesta.setDescripcion("Consulta aislada de integración");
        propuesta.setFechaCreacion(LocalDate.now());
        propuesta.setEstado(estado);
        propuesta.setCategoria(TipoCategoria.GENERAL);
        return propuestaRepository.saveAndFlush(propuesta);
    }

    private void registrarHistorial(Propuesta propuesta, Ciudadano responsable, String accion) {
        HistorialPropuesta historial = new HistorialPropuesta();
        historial.setPropuesta(propuesta);
        historial.setResponsable(responsable);
        historial.setAccion(accion);
        historial.setCambiosJson("{}");
        historialPropuestaRepository.saveAndFlush(historial);
    }

    private String token(com.almavota.entity.Usuario usuario) {
        return jwtService.generarToken(usuario.getEmail(), usuario.getRol());
    }

    private static String correoUnico() {
        return "usuario-" + UUID.randomUUID() + "@example.test";
    }

    private static String ipUnica() {
        return "198.51.100." + (2 + (int) (Math.random() * 250));
    }
}
