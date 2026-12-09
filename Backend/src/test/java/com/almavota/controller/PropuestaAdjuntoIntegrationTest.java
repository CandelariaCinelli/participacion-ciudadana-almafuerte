package com.almavota.controller;

import com.almavota.AlmaVotaApplication;
import com.almavota.entity.Administrador;
import com.almavota.entity.Ciudadano;
import com.almavota.entity.Propuesta;
import com.almavota.enums.TipoCategoria;
import com.almavota.enums.TipoEstado;
import com.almavota.enums.TipoRol;
import com.almavota.repository.CiudadanoRepository;
import com.almavota.repository.PropuestaAdjuntoRepository;
import com.almavota.repository.PropuestaRepository;
import com.almavota.repository.UsuarioRepository;
import com.almavota.service.JwtService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest(classes = AlmaVotaApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PropuestaAdjuntoIntegrationTest {
    private static final Path DIRECTORIO_ADJUNTOS = Path.of(
            System.getProperty("java.io.tmpdir"),
            "almavota-adjuntos-" + UUID.randomUUID()
    );

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private CiudadanoRepository ciudadanoRepository;
    @Autowired private PropuestaRepository propuestaRepository;
    @Autowired private PropuestaAdjuntoRepository adjuntoRepository;
    @Autowired private UsuarioRepository usuarioRepository;

    private String tokenCiudadano;
    private String tokenAdministrador;

    @DynamicPropertySource
    static void configurarAlmacenamientoTemporal(DynamicPropertyRegistry registro) {
        registro.add("almavota.adjuntos.directorio", DIRECTORIO_ADJUNTOS::toString);
    }

    @BeforeEach
    void prepararCiudadano() {
        String email = "adjuntos-" + UUID.randomUUID() + "@example.test";
        Ciudadano ciudadano = new Ciudadano();
        ciudadano.setNombre("Ciudadano adjuntos");
        ciudadano.setEmail(email);
        ciudadano.setDni("9" + UUID.randomUUID().toString().substring(0, 7));
        ciudadano.setPassword("hash");
        ciudadano.setRol(TipoRol.CIUDADANO);
        ciudadanoRepository.saveAndFlush(ciudadano);
        tokenCiudadano = jwtService.generarToken(email, TipoRol.CIUDADANO);

        Administrador administrador = new Administrador();
        administrador.setNombre("Admin adjuntos");
        administrador.setEmail("admin-adjuntos-" + UUID.randomUUID() + "@example.test");
        administrador.setPassword("hash");
        administrador.setRol(TipoRol.ADMINISTRADOR);
        usuarioRepository.saveAndFlush(administrador);
        tokenAdministrador = jwtService.generarToken(administrador.getEmail(), TipoRol.ADMINISTRADOR);
    }

    @AfterAll
    static void limpiarAlmacenamientoTemporal() throws IOException {
        if (!Files.exists(DIRECTORIO_ADJUNTOS)) return;
        try (var rutas = Files.walk(DIRECTORIO_ADJUNTOS)) {
            for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(ruta);
            }
        }
    }

    @Test
    void ciudadanoPuedeCrearPropuestaConWordYDescargarSoloElAdjuntoAsociado() throws Exception {
        byte[] documento = docxValido();
        String titulo = "Propuesta adjunta " + UUID.randomUUID();

        mockMvc.perform(crearConAdjuntos(titulo, docx("../../acta.docx", documento))
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isOk());

        Propuesta propuesta = propuestaRepository.findAll().stream()
                .filter(item -> titulo.equals(item.getTitulo()))
                .findFirst()
                .orElseThrow();
        var adjunto = adjuntoRepository
                .findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(propuesta.getIdPropuesta())
                .getFirst();

        assertThat(adjunto.getNombreArchivo()).isEqualTo("acta.docx");
        assertThat(adjunto.getNombreAlmacenamiento()).matches("[0-9a-fA-F-]{36}\\.docx");
        assertThat(DIRECTORIO_ADJUNTOS.resolve(adjunto.getNombreAlmacenamiento())).exists();

        mockMvc.perform(get("/propuestas/{id}/adjuntos/{idAdjunto}", propuesta.getIdPropuesta(), adjunto.getIdAdjunto()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(documento));

        Propuesta otraPropuesta = guardarPropuesta("Otra propuesta " + UUID.randomUUID());
        mockMvc.perform(get("/propuestas/{id}/adjuntos/{idAdjunto}",
                        otraPropuesta.getIdPropuesta(),
                        adjunto.getIdAdjunto()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/propuestas/{id}/adjuntos", propuesta.getIdPropuesta()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreArchivo").value("acta.docx"));
        mockMvc.perform(get("/propuestas/traer"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("acta.docx")));
    }

    @Test
    void admiteDosArchivosPdfYDocYElAdministradorPuedeAgregarSinSuperarElLimite() throws Exception {
        String titulo = "Dos adjuntos " + UUID.randomUUID();
        mockMvc.perform(crearConAdjuntos(
                        titulo,
                        pdf("resumen.pdf", pdfValido()),
                        doc("informe.doc", docValido()))
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isOk());

        Propuesta propuesta = propuestaRepository.findAll().stream()
                .filter(item -> titulo.equals(item.getTitulo()))
                .findFirst()
                .orElseThrow();
        assertThat(adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(
                propuesta.getIdPropuesta())).hasSize(2);

        mockMvc.perform(actualizarConAdjunto(propuesta, pdf("tercero.pdf", pdfValido()))
                        .header("Authorization", "Bearer " + tokenAdministrador))
                .andExpect(status().isBadRequest());
        assertThat(adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(
                propuesta.getIdPropuesta())).hasSize(2);
    }

    @Test
    void rechazaMasDeDosArchivosSinPersistirLaPropuesta() throws Exception {
        String titulo = "Exceso adjuntos " + UUID.randomUUID();
        byte[] pdf = pdfValido();

        mockMvc.perform(crearConAdjuntos(
                        titulo,
                        pdf("uno.pdf", pdf),
                        pdf("dos.pdf", pdf),
                        pdf("tres.pdf", pdf))
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isBadRequest());

        assertThat(propuestaRepository.findAll()).noneMatch(item -> titulo.equals(item.getTitulo()));
    }

    @Test
    void rechazaUnPdfConContenidoFalso() throws Exception {
        String titulo = "Formato inválido " + UUID.randomUUID();
        byte[] contenidoFalso = "%PDF-no-es-un-pdf".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

        mockMvc.perform(crearConAdjuntos(titulo, pdf("falso.pdf", contenidoFalso))
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isBadRequest());

        assertThat(propuestaRepository.findAll()).noneMatch(item -> titulo.equals(item.getTitulo()));
    }

    @Test
    void rechazaArchivosDeMasDe10Mb() throws Exception {
        String titulo = "Archivo demasiado grande " + UUID.randomUUID();
        byte[] contenido = new byte[10 * 1024 * 1024 + 1];
        byte[] firma = "%PDF-1.7".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        System.arraycopy(firma, 0, contenido, 0, firma.length);
        byte[] fin = "%%EOF".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        System.arraycopy(fin, 0, contenido, contenido.length - fin.length, fin.length);

        mockMvc.perform(crearConAdjuntos(titulo, pdf("grande.pdf", contenido))
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isPayloadTooLarge());

        assertThat(propuestaRepository.findAll()).noneMatch(item -> titulo.equals(item.getTitulo()));
    }

    @Test
    void visitanteNoPuedeCrearYCiudadanoNoPuedeAdjuntarAUnaPropuestaExistente() throws Exception {
        String titulo = "Propuesta protegida " + UUID.randomUUID();

        mockMvc.perform(crearConAdjuntos(titulo, pdf("archivo.pdf", pdfValido())))
                .andExpect(status().isUnauthorized());

        Propuesta propuesta = guardarPropuesta(titulo);
        MockMultipartHttpServletRequestBuilder modificar = multipart(
                "/propuestas/editar/{id}",
                propuesta.getIdPropuesta()
        ).file(partePropuesta(titulo)).file(pdf("ajeno.pdf", pdfValido()));
        modificar.with(request -> {
            request.setMethod("PUT");
            return request;
        });

        mockMvc.perform(modificar.header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isForbidden());

        assertThat(adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(
                propuesta.getIdPropuesta())).isEmpty();
    }

    @Test
    void soloAdministradorPuedeEliminarPropuestaYSeEliminanSusAdjuntos() throws Exception {
        String titulo = "Propuesta para eliminar " + UUID.randomUUID();
        mockMvc.perform(crearConAdjuntos(titulo, pdf("acta.pdf", pdfValido()))
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isOk());

        Propuesta propuesta = propuestaRepository.findAll().stream()
                .filter(item -> titulo.equals(item.getTitulo()))
                .findFirst()
                .orElseThrow();
        var adjunto = adjuntoRepository
                .findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(propuesta.getIdPropuesta())
                .getFirst();
        Path archivoAdjunto = DIRECTORIO_ADJUNTOS.resolve(adjunto.getNombreAlmacenamiento());
        assertThat(archivoAdjunto).exists();

        mockMvc.perform(delete("/propuestas/eliminar/{id}", propuesta.getIdPropuesta()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/propuestas/eliminar/{id}", propuesta.getIdPropuesta())
                        .header("Authorization", "Bearer " + tokenCiudadano))
                .andExpect(status().isForbidden());
        assertThat(propuestaRepository.existsById(propuesta.getIdPropuesta())).isTrue();

        mockMvc.perform(delete("/propuestas/eliminar/{id}", propuesta.getIdPropuesta())
                        .header("Authorization", "Bearer " + tokenAdministrador))
                .andExpect(status().isOk())
                .andExpect(content().string("Propuesta eliminada con éxito"));

        assertThat(propuestaRepository.existsById(propuesta.getIdPropuesta())).isFalse();
        assertThat(adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(
                propuesta.getIdPropuesta())).isEmpty();
        assertThat(archivoAdjunto).doesNotExist();
    }

    @Test
    void permiteCrearPropuestaSinAdjuntos() throws Exception {
        String titulo = "Sin adjuntos " + UUID.randomUUID();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/propuestas/crear")
                        .header("Authorization", "Bearer " + tokenCiudadano)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPropuesta(titulo)))
                .andExpect(status().isOk());

        Propuesta propuesta = propuestaRepository.findAll().stream()
                .filter(item -> titulo.equals(item.getTitulo()))
                .findFirst()
                .orElseThrow();
        assertThat(adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(
                propuesta.getIdPropuesta())).isEmpty();
    }

    private MockMultipartHttpServletRequestBuilder crearConAdjuntos(String titulo, MockMultipartFile... archivos) {
        MockMultipartHttpServletRequestBuilder solicitud = multipart("/propuestas/crear")
                .file(partePropuesta(titulo));
        for (MockMultipartFile archivo : archivos) solicitud.file(archivo);
        return solicitud;
    }

    private MockMultipartFile partePropuesta(String titulo) {
        return new MockMultipartFile(
                "propuesta",
                "propuesta.json",
                MediaType.APPLICATION_JSON_VALUE,
                jsonPropuesta(titulo).getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );
    }

    private String jsonPropuesta(String titulo) {
        return """
                {
                  "titulo": "%s",
                  "descripcion": "Propuesta con documentos de prueba",
                  "categoria": "GENERAL",
                  "imagenes": []
                }
                """.formatted(titulo);
    }

    private Propuesta guardarPropuesta(String titulo) {
        Propuesta propuesta = new Propuesta();
        propuesta.setTitulo(titulo);
        propuesta.setDescripcion("Propuesta para prueba de adjuntos");
        propuesta.setCategoria(TipoCategoria.GENERAL);
        propuesta.setEstado(TipoEstado.PENDIENTE);
        return propuestaRepository.saveAndFlush(propuesta);
    }

    private MockMultipartFile pdf(String nombre, byte[] contenido) {
        return new MockMultipartFile("adjuntos", nombre, "application/pdf", contenido);
    }

    private MockMultipartFile docx(String nombre, byte[] contenido) {
        return new MockMultipartFile(
                "adjuntos",
                nombre,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                contenido
        );
    }

    private MockMultipartFile doc(String nombre, byte[] contenido) {
        return new MockMultipartFile("adjuntos", nombre, "application/msword", contenido);
    }

    private MockMultipartHttpServletRequestBuilder actualizarConAdjunto(
            Propuesta propuesta,
            MockMultipartFile archivo
    ) {
        MockMultipartHttpServletRequestBuilder solicitud = multipart(
                "/propuestas/editar/{id}",
                propuesta.getIdPropuesta()
        ).file(partePropuesta(propuesta.getTitulo())).file(archivo);
        solicitud.with(request -> {
            request.setMethod("PUT");
            return request;
        });
        return solicitud;
    }

    private byte[] pdfValido() {
        return "%PDF-1.7\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\nstartxref\n0\n%%EOF"
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    }

    private byte[] docValido() {
        byte[] firma = {(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0, (byte) 0xa1, (byte) 0xb1, 0x1a, (byte) 0xe1};
        byte[] contenido = "WordDocument".getBytes(java.nio.charset.StandardCharsets.UTF_16LE);
        byte[] documento = new byte[1536];
        System.arraycopy(firma, 0, documento, 0, firma.length);
        documento[28] = (byte) 0xfe;
        documento[29] = (byte) 0xff;
        documento[26] = 3;
        documento[30] = 9;
        documento[32] = 6;
        documento[44] = 1;
        documento[48] = 1;
        documento[56] = 0;
        documento[57] = 0x10;
        documento[58] = 0;
        documento[59] = 0;
        documento[76] = 0;
        documento[77] = 0;
        documento[78] = 0;
        documento[79] = 0;
        System.arraycopy(contenido, 0, documento, 1024, contenido.length);
        return documento;
    }

    private byte[] docxValido() throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(salida)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <Types><Override PartName="/word/document.xml"
                    ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>
                    """.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<document/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return salida.toByteArray();
    }
}
