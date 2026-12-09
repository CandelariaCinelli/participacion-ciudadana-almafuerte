package com.almavota.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/** Publica los archivos subidos sin exponer otras rutas del sistema de archivos. */
@Configuration
public class ImagenesWebConfig implements WebMvcConfigurer {
    @Value("${almavota.uploads.directorio:uploads}")
    private String directorioAlmacenamiento;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ubicacion = Path.of(directorioAlmacenamiento, "imagenes")
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();
        registry.addResourceHandler("/imagenes/**")
                .addResourceLocations(ubicacion)
                .setCachePeriod(3600);
    }
}
