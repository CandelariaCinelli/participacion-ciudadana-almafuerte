package com.almavota.service;

import com.almavota.dto.PropuestaAdjuntoResponseDTO;
import com.almavota.entity.Propuesta;
import com.almavota.entity.PropuestaAdjunto;
import com.almavota.repository.PropuestaAdjuntoRepository;
import com.almavota.repository.PropuestaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

@Service
public class PropuestaAdjuntoService {
    private static final int MAXIMO_ADJUNTOS = 2;
    private static final long MAXIMO_BYTES = 10L * 1024 * 1024;
    private static final int MAXIMO_CONTENT_TYPES_BYTES = 64 * 1024;

    private final PropuestaAdjuntoRepository adjuntoRepository;
    private final PropuestaRepository propuestaRepository;

    @Value("${almavota.adjuntos.directorio:${user.home}/.almavota/adjuntos}")
    private String directorioAlmacenamiento;

    public PropuestaAdjuntoService(
            PropuestaAdjuntoRepository adjuntoRepository,
            PropuestaRepository propuestaRepository
    ) {
        this.adjuntoRepository = adjuntoRepository;
        this.propuestaRepository = propuestaRepository;
    }

    public List<PropuestaAdjuntoResponseDTO> guardar(Propuesta propuesta, List<MultipartFile> archivos) {
        if (archivos == null || archivos.isEmpty()) return List.of();

        int existentes = adjuntoRepository
                .findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(propuesta.getIdPropuesta()).size();
        if (archivos.size() + existentes > MAXIMO_ADJUNTOS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Una propuesta puede tener como máximo 2 adjuntos.");
        }

        Path directorio = directorioSeguro();
        List<Path> temporales = new ArrayList<>();
        List<Path> almacenados = new ArrayList<>();
        List<PropuestaAdjunto> metadatos = new ArrayList<>();
        try {
            Files.createDirectories(directorio);
            for (MultipartFile archivo : archivos) {
                if (archivo.isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo adjunto está vacío.");
                }
                if (archivo.getSize() > MAXIMO_BYTES) {
                    throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "Cada adjunto debe pesar como máximo 10 MB.");
                }

                Path temporal = Files.createTempFile(directorio, "adjunto-", ".tmp");
                temporales.add(temporal);
                try (InputStream entrada = archivo.getInputStream()) {
                    Files.copy(entrada, temporal, StandardCopyOption.REPLACE_EXISTING);
                }
                long tamano = Files.size(temporal);
                if (tamano == 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo adjunto está vacío.");
                }
                if (tamano > MAXIMO_BYTES) {
                    throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "Cada adjunto debe pesar como máximo 10 MB.");
                }

                FormatoAdjunto formato = detectarFormato(temporal);
                String extensionEnviada = extension(archivo.getOriginalFilename());
                if (formato == null || !formato.extension().equals(extensionEnviada)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Solo se aceptan archivos PDF, DOC o DOCX válidos."
                    );
                }

                String nombreAlmacenamiento = UUID.randomUUID() + "." + formato.extension();
                Path destino = directorio.resolve(nombreAlmacenamiento).normalize();
                if (!directorio.equals(destino.getParent())) {
                    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el adjunto.");
                }
                Files.move(temporal, destino);
                temporales.remove(temporal);
                almacenados.add(destino);

                PropuestaAdjunto metadato = new PropuestaAdjunto();
                metadato.setPropuesta(propuesta);
                metadato.setNombreArchivo(nombreSeguro(archivo.getOriginalFilename(), formato.extension()));
                metadato.setNombreAlmacenamiento(nombreAlmacenamiento);
                metadato.setTipoMime(formato.tipoMime());
                metadato.setTamanoBytes(tamano);
                metadatos.add(metadato);
            }

            List<PropuestaAdjunto> guardados = adjuntoRepository.saveAllAndFlush(metadatos);
            eliminarAlmacenadosSiHayRollback(almacenados);
            return guardados.stream().map(this::aResponse).toList();
        } catch (IOException error) {
            eliminarArchivos(temporales);
            eliminarArchivos(almacenados);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudieron guardar los adjuntos.", error);
        } catch (RuntimeException error) {
            eliminarArchivos(temporales);
            eliminarArchivos(almacenados);
            throw error;
        }
    }

    public List<PropuestaAdjuntoResponseDTO> listar(Long idPropuesta) {
        validarPropuesta(idPropuesta);
        return adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(idPropuesta)
                .stream()
                .map(this::aResponse)
                .toList();
    }

    public PropuestaAdjuntoDescarga obtenerDescarga(Long idPropuesta, Long idAdjunto) {
        validarPropuesta(idPropuesta);
        PropuestaAdjunto adjunto = adjuntoRepository
                .findByIdAdjuntoAndPropuesta_IdPropuesta(idAdjunto, idPropuesta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el adjunto solicitado."));
        if (!esMimePermitido(adjunto.getTipoMime())
                || adjunto.getNombreAlmacenamiento() == null
                || !adjunto.getNombreAlmacenamiento().matches("[0-9a-fA-F-]{36}\\.(pdf|doc|docx)")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el adjunto solicitado.");
        }

        Path directorio = directorioSeguro();
        Path archivo = directorio.resolve(adjunto.getNombreAlmacenamiento()).normalize();
        if (!directorio.equals(archivo.getParent()) || !Files.isRegularFile(archivo)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el archivo adjunto.");
        }
        return new PropuestaAdjuntoDescarga(
                new FileSystemResource(archivo),
                adjunto.getNombreArchivo(),
                adjunto.getTipoMime(),
                adjunto.getTamanoBytes()
        );
    }

    public void eliminarDePropuesta(Long idPropuesta) {
        List<PropuestaAdjunto> adjuntos =
                adjuntoRepository.findAllByPropuesta_IdPropuestaOrderByIdAdjuntoAsc(idPropuesta);
        List<Path> archivos = adjuntos.stream()
                .map(adjunto -> directorioSeguro().resolve(adjunto.getNombreAlmacenamiento()).normalize())
                .filter(archivo -> archivo.getParent().equals(directorioSeguro()))
                .toList();
        adjuntoRepository.deleteAllByPropuesta_IdPropuesta(idPropuesta);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_COMMITTED) eliminarArchivos(archivos);
                }
            });
        } else {
            eliminarArchivos(archivos);
        }
    }

    private void validarPropuesta(Long idPropuesta) {
        if (idPropuesta == null || !propuestaRepository.existsById(idPropuesta)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la propuesta solicitada.");
        }
    }

    private PropuestaAdjuntoResponseDTO aResponse(PropuestaAdjunto adjunto) {
        return new PropuestaAdjuntoResponseDTO(
                adjunto.getIdAdjunto(),
                adjunto.getNombreArchivo(),
                adjunto.getTipoMime(),
                adjunto.getTamanoBytes(),
                "/propuestas/" + adjunto.getPropuesta().getIdPropuesta()
                        + "/adjuntos/" + adjunto.getIdAdjunto()
        );
    }

    private Path directorioSeguro() {
        return Path.of(directorioAlmacenamiento).toAbsolutePath().normalize();
    }

    private FormatoAdjunto detectarFormato(Path archivo) throws IOException {
        byte[] datos = Files.readAllBytes(archivo);
        if (datos.length >= 5
                && datos[0] == '%' && datos[1] == 'P' && datos[2] == 'D' && datos[3] == 'F' && datos[4] == '-') {
            int inicioCola = Math.max(0, datos.length - 1024);
            if (contiene(datos, inicioCola, datos.length, "%%EOF".getBytes(StandardCharsets.US_ASCII))) {
                return new FormatoAdjunto("pdf", "application/pdf");
            }
        }

        byte[] firmaOle = {(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0, (byte) 0xa1, (byte) 0xb1, 0x1a, (byte) 0xe1};
        if (esDocumentoCompuestoWord(datos, firmaOle)) {
            return new FormatoAdjunto("doc", "application/msword");
        }

        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            ZipEntry tipos = zip.getEntry("[Content_Types].xml");
            ZipEntry documento = zip.getEntry("word/document.xml");
            if (tipos == null || documento == null || tipos.getSize() > MAXIMO_CONTENT_TYPES_BYTES) {
                return null;
            }

            byte[] contenidoTipos;
            try (InputStream entrada = zip.getInputStream(tipos)) {
                contenidoTipos = entrada.readNBytes(MAXIMO_CONTENT_TYPES_BYTES + 1);
            }
            String xml = new String(contenidoTipos, StandardCharsets.UTF_8);
            if (contenidoTipos.length <= MAXIMO_CONTENT_TYPES_BYTES
                    && xml.contains("application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml")) {
                return new FormatoAdjunto(
                        "docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                );
            }
        } catch (ZipException error) {
            return null;
        }
        return null;
    }

    private boolean esDocumentoCompuestoWord(byte[] datos, byte[] firma) {
        if (datos.length < 1024 || !empiezaCon(datos, firma)) return false;
        ByteBuffer encabezado = ByteBuffer.wrap(datos).order(ByteOrder.LITTLE_ENDIAN);
        int version = Short.toUnsignedInt(encabezado.getShort(26));
        int desplazamientoSector = Short.toUnsignedInt(encabezado.getShort(30));
        int desplazamientoMiniSector = Short.toUnsignedInt(encabezado.getShort(32));
        int cantidadSectoresFat = encabezado.getInt(44);
        long primerSectorDirectorio = Integer.toUnsignedLong(encabezado.getInt(48));
        long tamanioSector = 1L << desplazamientoSector;
        long cantidadSectores = (datos.length - 512L) / tamanioSector;
        boolean cabeceraCompuestaValida = encabezado.get(28) == (byte) 0xfe
                && encabezado.get(29) == (byte) 0xff
                && (version == 3 && desplazamientoSector == 9 || version == 4 && desplazamientoSector == 12)
                && desplazamientoMiniSector == 6
                && cantidadSectoresFat > 0
                && primerSectorDirectorio < cantidadSectores
                && encabezado.getInt(56) == 4096;
        return cabeceraCompuestaValida
                && (contiene(datos, 512, datos.length, "WordDocument".getBytes(StandardCharsets.US_ASCII))
                || contiene(datos, 512, datos.length, "WordDocument".getBytes(StandardCharsets.UTF_16LE)));
    }

    private String extension(String nombreOriginal) {
        if (nombreOriginal == null) return "";
        String normalizado = nombreOriginal.replace('\\', '/');
        int punto = normalizado.lastIndexOf('.');
        return punto < 0 ? "" : normalizado.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    private String nombreSeguro(String nombreOriginal, String extension) {
        String nombre = nombreOriginal == null ? "" : nombreOriginal.replace('\\', '/');
        int separador = nombre.lastIndexOf('/');
        if (separador >= 0) nombre = nombre.substring(separador + 1);
        nombre = nombre.replaceAll("[\\p{Cntrl}<>:\"|?*]", "_").trim();
        if (nombre.isBlank() || nombre.equals(".") || nombre.equals("..")) {
            nombre = "adjunto." + extension;
        }
        return nombre.length() > 255 ? nombre.substring(nombre.length() - 255) : nombre;
    }

    private boolean empiezaCon(byte[] datos, byte[] prefijo) {
        if (datos.length < prefijo.length) return false;
        for (int indice = 0; indice < prefijo.length; indice++) {
            if (datos[indice] != prefijo[indice]) return false;
        }
        return true;
    }

    private boolean contiene(byte[] datos, int inicio, int fin, byte[] buscado) {
        for (int indice = inicio; indice <= fin - buscado.length; indice++) {
            boolean coincide = true;
            for (int posicion = 0; posicion < buscado.length; posicion++) {
                if (datos[indice + posicion] != buscado[posicion]) {
                    coincide = false;
                    break;
                }
            }
            if (coincide) return true;
        }
        return false;
    }

    private boolean esMimePermitido(String tipoMime) {
        return "application/pdf".equals(tipoMime)
                || "application/msword".equals(tipoMime)
                || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(tipoMime);
    }

    private void eliminarAlmacenadosSiHayRollback(List<Path> archivos) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) eliminarArchivos(archivos);
            }
        });
    }

    private void eliminarArchivos(List<Path> archivos) {
        for (Path archivo : archivos) {
            try {
                Files.deleteIfExists(archivo);
            } catch (IOException error) {
                throw new IllegalStateException("No se pudo limpiar un archivo temporal de propuesta.", error);
            }
        }
    }

    private record FormatoAdjunto(String extension, String tipoMime) {
    }
}
