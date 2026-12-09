package com.almavota.controller;

import com.almavota.entity.Auditor;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Propuesta;
import com.almavota.AlmaVotaApplication;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.enums.EstadoVerificacion;
import com.almavota.repository.CiudadanoRepository;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = AlmaVotaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FlujosApiIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CiudadanoRepository ciudadanoRepository;
    @Autowired private PropuestaRepository propuestaRepository;

    private Ciudadano ciudadano;
    private String tokenCiudadano;
    private String tokenAuditor;
    private Propuesta propuestaActiva;

    @BeforeEach
    void prepararDatos() {
        ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano Integración");
        ciudadano.setEmail("ciudadano-" + System.nanoTime() + "@example.test");
        ciudadano.setDni(Long.toString(System.nanoTime()).substring(0, 8));
        ciudadano.setPassword("hash");
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadano.setEstadoVerificacion(EstadoVerificacion.VERIFICADO);
        ciudadanoRepository.saveAndFlush(ciudadano);
        tokenCiudadano = jwtService.generarToken(ciudadano.getEmail(), TipoRol.CIUDADANO);

        Auditor auditor = new Auditor();
        auditor.setNombre("Auditor Integración");
        auditor.setEmail("auditor-" + System.nanoTime() + "@example.test");
        auditor.setPassword("hash");
        auditor.setRol(TipoRol.AUDITOR);
        usuarioRepository.saveAndFlush(auditor);
        tokenAuditor = jwtService.generarToken(auditor.getEmail(), TipoRol.AUDITOR);

        propuestaActiva = new Propuesta();
        propuestaActiva.setTitulo("Propuesta activa " + System.nanoTime());
        propuestaActiva.setDescripcion("Descripción de integración");
        propuestaActiva.setFechaCreacion(LocalDate.now());
        propuestaActiva.setEstado(TipoEstado.EN_PROGRESO);
        propuestaActiva.setCategoria(TipoCategoria.GENERAL);
        propuestaRepository.saveAndFlush(propuestaActiva);
    }

    @Test
    void ciudadanoPuedeVotarUnaVezYRecibe409AlRepetir() throws Exception {
        String cuerpo = "{\"idPropuesta\":" + propuestaActiva.getIdPropuesta()
                + ",\"voto\":\"A_FAVOR\"}";

        mockMvc.perform(post("/votos/propuesta")
                        .header("Authorization", "Bearer " + tokenCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").isNotEmpty())
                .andExpect(jsonPath("$.idVoto").doesNotExist())
                .andExpect(jsonPath("$.voto").doesNotExist())
                .andExpect(jsonPath("$.comprobante").doesNotExist());

        mockMvc.perform(post("/votos/propuesta")
                        .header("Authorization", "Bearer " + tokenCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.comprobante").doesNotExist());
    }

    @Test
    void administradorNoPuedeEliminarCiudadanoConParticipacionesYSeConservanLosDatos() throws Exception {
        String cuerpo = "{\"idPropuesta\":" + propuestaActiva.getIdPropuesta()
                + ",\"voto\":\"A_FAVOR\"}";
        mockMvc.perform(post("/votos/propuesta")
                        .header("Authorization", "Bearer " + tokenCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/ciudadanos/eliminar/" + ciudadano.getIdUsuario())
                        .header("Authorization", "Bearer " + tokenAdministrador()))
                .andExpect(status().isConflict());

        org.assertj.core.api.Assertions.assertThat(
                ciudadanoRepository.existsById(ciudadano.getIdUsuario())).isTrue();
    }

    @Test
    void administradorPuedeEliminarCiudadanoSinParticipaciones() throws Exception {
        mockMvc.perform(delete("/ciudadanos/eliminar/" + ciudadano.getIdUsuario())
                        .header("Authorization", "Bearer " + tokenAdministrador()))
                .andExpect(status().isOk());

        org.assertj.core.api.Assertions.assertThat(
                ciudadanoRepository.existsById(ciudadano.getIdUsuario())).isFalse();
    }

    @Test
    void traerCiudadanoPendienteDevuelve200ConElContratoDelListado() throws Exception {
        ciudadano.setEstadoVerificacion(EstadoVerificacion.PENDIENTE);
        ciudadanoRepository.saveAndFlush(ciudadano);

        mockMvc.perform(get("/ciudadanos/traer/" + ciudadano.getIdUsuario())
                        .header("Authorization", "Bearer " + tokenAdministrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(ciudadano.getIdUsuario()))
                .andExpect(jsonPath("$.email").value(ciudadano.getEmail()))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.resueltoPor").doesNotExist());
    }

    @Test
    void traerCiudadanoVerificadoDevuelve200SinExponerRelacionesNiSecretos() throws Exception {
        com.almavota.entity.Administrador resolutor = new com.almavota.entity.Administrador();
        resolutor.setNombre("Resolutor QA");
        resolutor.setEmail("resolutor-" + System.nanoTime() + "@example.test");
        resolutor.setPassword("hash");
        resolutor.setRol(TipoRol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(resolutor);
        ciudadano.setEstadoVerificacion(EstadoVerificacion.VERIFICADO);
        ciudadano.setAdministradorResolucion(resolutor);
        ciudadano.setFechaResolucion(java.time.Instant.now());
        ciudadanoRepository.saveAndFlush(ciudadano);

        String cuerpo = mockMvc.perform(get("/ciudadanos/traer/" + ciudadano.getIdUsuario())
                        .header("Authorization", "Bearer " + tokenAdministrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("VERIFICADO"))
                .andExpect(jsonPath("$.resueltoPor").value("Resolutor QA"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.administradorResolucion").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(cuerpo)
                .doesNotContain("hash")
                .doesNotContain("hibernateLazyInitializer")
                .doesNotContain("\"rol\"");
    }

    @Test
    void traerCiudadanoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/ciudadanos/traer/999999999")
                        .header("Authorization", "Bearer " + tokenAdministrador()))
                .andExpect(status().isNotFound());
    }

    @Test
    void traerCiudadanoExigeRolAdministrador() throws Exception {
        mockMvc.perform(get("/ciudadanos/traer/" + ciudadano.getIdUsuario()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/ciudadanos/traer/" + ciudadano.getIdUsuario())
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isForbidden());
    }

    private String tokenAdministrador() {
        com.almavota.entity.Administrador admin = new com.almavota.entity.Administrador();
        admin.setNombre("Admin Integración");
        admin.setEmail("admin-" + System.nanoTime() + "@example.test");
        admin.setPassword("hash");
        admin.setRol(TipoRol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(admin);
        return jwtService.generarToken(admin.getEmail(), TipoRol.ADMINISTRADOR);
    }

    @Test
    void protegeLosVotosContraSesionesAusentesYRolesIncorrectos() throws Exception {
        String cuerpo = "{\"idPropuesta\":" + propuestaActiva.getIdPropuesta()
                + ",\"voto\":\"A_FAVOR\"}";

        mockMvc.perform(post("/votos/propuesta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/votos/propuesta")
                        .header("Authorization", "Bearer " + tokenAuditor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isForbidden());
    }

    @Test
    void devuelve400SiElCuerpoDelVotoNoEsJsonValido() throws Exception {
        mockMvc.perform(post("/votos/propuesta")
                        .header("Authorization", "Bearer " + tokenCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void devuelve401CuandoLasCredencialesNoCorrespondenAUnaCuenta() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"inexistente@example.test\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ciudadanoPuedeCrearPropuestaYElServidorLaDejaPendiente() throws Exception {
        String titulo = "Propuesta de integración " + System.nanoTime();
        mockMvc.perform(post("/propuestas/crear")
                        .header("Authorization", "Bearer " + tokenCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "titulo": "%s",
                                  "descripcion": "Contenido de prueba",
                                  "categoria": "SALUD",
                                  "estado": "EN_PROGRESO"
                                }
                                """.formatted(titulo)))
                .andExpect(status().isOk())
                .andExpect(content().string("Propuesta creada con éxito"));

        org.assertj.core.api.Assertions.assertThat(propuestaRepository.findAll())
                .anySatisfy(propuesta -> {
                    org.assertj.core.api.Assertions.assertThat(propuesta.getTitulo()).isEqualTo(titulo);
                    org.assertj.core.api.Assertions.assertThat(propuesta.getEstado()).isEqualTo(TipoEstado.PENDIENTE);
                });
    }
}
