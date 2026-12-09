# Inventario de imágenes de demostración (Backend/seed/imagenes)

Estado: **PENDIENTE de revisión manual** antes de publicar el repositorio.

## Verificación automática (realizada)

- 33 archivos JPG en `Backend/seed/imagenes/`, entre 5 KB y 86 KB, dimensiones entre 138 px y 738 px de alto.
- Metadatos EXIF: ninguna imagen contiene etiquetas GPS ni de cámara/fabricante.
- Duplicados: las 33 imágenes son idénticas byte a byte (SHA-256) a los 33 archivos de `Backend/uploads/imagenes/`. Por ello `uploads/` no aporta contenido adicional y se excluye de la copia.
- Por el tamaño y las proporciones (p. ej. 678x452, 597x335), parecen ilustraciones o imágenes de stock, pero esto no está confirmado.

## Lo que no puede verificarse automáticamente

- Presencia de rostros, placas, documentos, logotipos de terceros o texto con datos personales.
- Licencia y origen de cada imagen.

## Acción requerida

1. Revisión visual de las 33 imágenes por una persona responsable.
2. Confirmar licencia o procedencia de cada imagen (o reemplazarla por una propia).
3. Si alguna imagen no puede publicarse: reemplazarla por un placeholder neutro. No hace falta mantener el nombre de archivo.

## Dependencias técnicas

- `ImagenAlmacenamientoIntegrationTest` (método `imagenesDemoVersionadasSeSirvenTrasRestaurarlasEnElDirectorioConfigurado`) lista el contenido de `seed/imagenes` con `Files.list`. Requiere que el directorio tenga archivos, pero no depende de nombres concretos.
