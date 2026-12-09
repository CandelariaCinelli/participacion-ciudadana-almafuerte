package com.almavota.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Recibe imágenes verificadas y devuelve rutas públicas para asociarlas a propuestas o debates. */
@RestController
@RequestMapping("/imagenes")
public class ImagenController {
    private static final int MAXIMO_IMAGENES = 5;
    private static final long MAXIMO_BYTES = 5L * 1024 * 1024;

    @Value("${almavota.uploads.directorio:uploads}")
    private String directorioAlmacenamiento;

    /** Valida las imágenes antes de escribirlas y responde con sus URL públicas. */
    @PostMapping
    public List<String> cargar(@RequestParam("imagenes") List<MultipartFile> archivos) {
        if (archivos == null || archivos.isEmpty() || archivos.size() > MAXIMO_IMAGENES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seleccioná entre 1 y 5 imágenes.");
        }

        List<byte[]> contenidos = new ArrayList<>();
        List<String> extensiones = new ArrayList<>();
        try {
            for (MultipartFile archivo : archivos) {
                if (archivo.isEmpty() || archivo.getSize() > MAXIMO_BYTES) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada imagen debe pesar como máximo 5 MB.");
                }
                byte[] contenido = archivo.getBytes();
                String extension = detectarFormato(contenido);
                if (extension == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usá imágenes PNG, JPEG o WebP válidas.");
                }
                contenidos.add(contenido);
                extensiones.add(extension);
            }
            Path directorio = Path.of(directorioAlmacenamiento, "imagenes").toAbsolutePath().normalize();
            Files.createDirectories(directorio);
            List<String> urls = new ArrayList<>();
            List<Path> escritos = new ArrayList<>();
            try {
                for (int indice = 0; indice < contenidos.size(); indice++) {
                    String nombre = UUID.randomUUID() + "." + extensiones.get(indice);
                    Path destino = directorio.resolve(nombre);
                    // CREATE_NEW impide sobrescribir un archivo existente.
                    Files.write(destino, contenidos.get(indice), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                    escritos.add(destino);
                    urls.add("/imagenes/" + nombre);
                }
            } catch (IOException error) {
                for (Path escrito : escritos) {
                    Files.deleteIfExists(escrito);
                }
                throw error;
            }
            return urls;
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudieron guardar las imágenes.", error);
        }
    }

    /** Reconoce el formato por su firma binaria y no por el nombre enviado por el navegador. */
    private String detectarFormato(byte[] datos) {
        if (datos.length >= 8
                && (datos[0] & 0xff) == 0x89 && datos[1] == 0x50 && datos[2] == 0x4e
                && datos[3] == 0x47 && datos[4] == 0x0d && datos[5] == 0x0a
                && datos[6] == 0x1a && datos[7] == 0x0a) {
            return "png";
        }
        if (datos.length >= 3 && (datos[0] & 0xff) == 0xff
                && (datos[1] & 0xff) == 0xd8 && (datos[2] & 0xff) == 0xff) {
            return "jpg";
        }
        if (datos.length >= 12 && datos[0] == 'R' && datos[1] == 'I'
                && datos[2] == 'F' && datos[3] == 'F' && datos[8] == 'W'
                && datos[9] == 'E' && datos[10] == 'B' && datos[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
