package com.almavota.controller;

import com.almavota.AlmaVotaApplication;
import com.almavota.enums.TipoRol;
import com.almavota.service.JwtService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.support.StaticWebApplicationContext;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifica carga y consulta de imágenes con H2 y un directorio temporal; no usa PostgreSQL ni uploads reales. */
@SpringBootTest(classes = AlmaVotaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ImagenAlmacenamientoIntegrationTest {
    private static final Path DIRECTORIO = Path.of(
            System.getProperty("java.io.tmpdir"), "almavota-imagenes-" + UUID.randomUUID());
    private static final byte[] PNG = {
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1, 2, 3, 4};
    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe0, 9, 8, 7};

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @DynamicPropertySource
    static void directorioTemporal(DynamicPropertyRegistry registro) {
        registro.add("almavota.uploads.directorio", DIRECTORIO::toString);
    }

    @AfterAll
    static void limpiar() throws IOException {
        if (!Files.exists(DIRECTORIO)) return;
        try (Stream<Path> rutas = Files.walk(DIRECTORIO)) {
            for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(ruta);
            }
        }
    }

    private String token(TipoRol rol) {
        return "Bearer " + jwtService.generarToken(rol.name().toLowerCase() + "@example.test", rol);
    }

    private static MockMultipartFile archivo(String nombre, byte[] contenido) {
        return new MockMultipartFile("imagenes", nombre, "image/png", contenido);
    }

    private String subir(String autorizacion, MockMultipartFile... archivos) throws Exception {
        var peticion = multipart("/imagenes");
        for (MockMultipartFile archivo : archivos) peticion.file(archivo);
        String cuerpo = mockMvc.perform(peticion.header("Authorization", autorizacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value(org.hamcrest.Matchers.matchesPattern(
                        "/imagenes/[0-9a-f-]{36}\\.(png|jpg)")))
                .andReturn().getResponse().getContentAsString();
        return cuerpo.replaceAll("^\\[\"|\"].*$", "");
    }

    @Test
    void imagenValidaSeSubeYSeConsultaPorHttpSinAutenticacion() throws Exception {
        String ruta = subir(token(TipoRol.CIUDADANO), archivo("../../foto.png", PNG));

        mockMvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PNG));
        assertThat(DIRECTORIO.resolve("imagenes").resolve(ruta.substring("/imagenes/".length()))).exists();
    }

    @Test
    void administradorTambienPuedeSubirYSeDetectaJpegPorContenido() throws Exception {
        String ruta = subir(token(TipoRol.ADMINISTRADOR), archivo("sin-extension", JPEG));
        assertThat(ruta).endsWith(".jpg");
    }

    @Test
    void rechazaContenidoNoImagenAunqueElNombreSeaPng() throws Exception {
        mockMvc.perform(multipart("/imagenes")
                        .file(archivo("falsa.png", "<script>alert(1)</script>".getBytes()))
                        .header("Authorization", token(TipoRol.CIUDADANO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rechazaArchivoVacioYCantidadExcesiva() throws Exception {
        mockMvc.perform(multipart("/imagenes").file(archivo("vacia.png", new byte[0]))
                        .header("Authorization", token(TipoRol.CIUDADANO)))
                .andExpect(status().isBadRequest());

        var seis = multipart("/imagenes");
        for (int i = 0; i < 6; i++) seis.file(archivo("i" + i + ".png", PNG));
        mockMvc.perform(seis.header("Authorization", token(TipoRol.CIUDADANO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rechazaImagenMayorACincoMegabytes() throws Exception {
        byte[] grande = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PNG, 0, grande, 0, PNG.length);
        mockMvc.perform(multipart("/imagenes").file(archivo("grande.png", grande))
                        .header("Authorization", token(TipoRol.CIUDADANO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void autorizacionDeSubidaSegunRol() throws Exception {
        mockMvc.perform(multipart("/imagenes").file(archivo("a.png", PNG)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(multipart("/imagenes").file(archivo("a.png", PNG))
                        .header("Authorization", token(TipoRol.AUDITOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void rutaRelativaExistenteSeSirveYNoPermiteSalirDelDirectorio() throws Exception {
        String nombre = UUID.randomUUID() + ".jpg";
        Path imagenes = Files.createDirectories(DIRECTORIO.resolve("imagenes"));
        Files.write(imagenes.resolve(nombre), JPEG);
        Files.writeString(DIRECTORIO.resolve("secreto.txt"), "no publico");

        mockMvc.perform(get("/imagenes/" + nombre))
                .andExpect(status().isOk())
                .andExpect(content().bytes(JPEG));
        mockMvc.perform(get("/imagenes/../secreto.txt")).andExpect(status().is4xxClientError());
        mockMvc.perform(get("/imagenes/%2e%2e/secreto.txt")).andExpect(status().is4xxClientError());
        mockMvc.perform(get("/imagenes/inexistente.png")).andExpect(status().isNotFound());
    }

    @Test
    void imagenesDemoVersionadasSeSirvenTrasRestaurarlasEnElDirectorioConfigurado() throws Exception {
        Path seed = Path.of("seed", "imagenes");
        Path imagenes = Files.createDirectories(DIRECTORIO.resolve("imagenes"));
        List<Path> origenes;
        try (Stream<Path> rutas = Files.list(seed)) {
            origenes = rutas.filter(Files::isRegularFile).toList();
        }
        assertThat(origenes).isNotEmpty();

        for (Path origen : origenes) {
            Files.copy(origen, imagenes.resolve(origen.getFileName()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        for (Path origen : origenes) {
            mockMvc.perform(get("/imagenes/" + origen.getFileName()))
                    .andExpect(status().isOk())
                    .andExpect(content().bytes(Files.readAllBytes(origen)));
        }
        // Las cargas nuevas siguen funcionando junto a las imágenes restauradas.
        String ruta = subir(token(TipoRol.CIUDADANO), archivo("nueva.png", PNG));
        mockMvc.perform(get(ruta)).andExpect(status().isOk()).andExpect(content().bytes(PNG));
    }

    @Test
    void archivosSubidosPersistenParaUnaNuevaInstanciaConElMismoDirectorio() throws Exception {
        String ruta = subir(token(TipoRol.CIUDADANO), archivo("a.png", PNG));
        String nombre = ruta.substring("/imagenes/".length());

        // Un manejador nuevo equivale a un backend reiniciado que apunta al mismo directorio.
        var contexto = new StaticWebApplicationContext();
        var manejador = new ResourceHttpRequestHandler();
        manejador.setApplicationContext(contexto);
        manejador.setLocationValues(List.of(DIRECTORIO.resolve("imagenes").toUri().toString()));
        manejador.afterPropertiesSet();
        var peticion = new MockHttpServletRequest("GET", ruta);
        peticion.setAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE, nombre);
        var respuesta = new MockHttpServletResponse();
        manejador.handleRequest(peticion, respuesta);

        assertThat(respuesta.getStatus()).isEqualTo(200);
        assertThat(respuesta.getContentAsByteArray()).isEqualTo(PNG);
    }
}
