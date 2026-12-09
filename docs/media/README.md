# Capturas y videos demostrativos

## Inventario

| Archivo | Funcionalidad | Formato | Tamaño | Estado |
|---|---|---|---|---|
| `capturas/PortalCiudadano.png` | Portal ciudadano: propuestas, debates y filtros | PNG | 0,18 MB | Versionada; sin datos personales |
| `capturas/InicioSesion.png` | Inicio de sesión ciudadano (campos vacíos) | PNG | 0,04 MB | Versionada; sin credenciales |
| `video/PanelAdministrador.mp4` | Panel del administrador: verificación y gestión | MP4 | 26,0 MB | Fuera del repositorio |
| `video/DetalleDePropuesta.mp4` | Detalle de propuesta y votación | MP4 | 12,4 MB | Fuera del repositorio |
| `video/PanelAuditor.mp4` | Portal auditor: resultados y consistencia | MP4 | 15,8 MB | Fuera del repositorio |

## Política

- Los videos (54 MB en total) no se versionan: `.gitignore` excluye `docs/media/video/*.mp4` para no inflar el historial.
- Publicación propuesta: adjuntarlos a una **GitHub Release** del repositorio y enlazarlos desde el README. Alternativa: alojarlos en una plataforma de video (enlace no listado).
- Las capturas se versionan porque son ligeras (menos de 0,2 MB cada una).

## Pendiente

- Revisar fotograma a fotograma los videos antes de publicarlos (no pude extraer fotogramas: no hay `ffmpeg` en el equipo). Verificar que no aparezcan correos, DNI, tokens ni la barra de direcciones con `#sesion=`.
- Recortar a una duración corta (menos de 3 minutos) si se desea usar en el README.
- Añadir capturas de la app móvil y del panel de administración si se quieren ampliar.