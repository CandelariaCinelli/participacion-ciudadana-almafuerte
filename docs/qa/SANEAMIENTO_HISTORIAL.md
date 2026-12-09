# Plan de saneamiento del historial y publicación

Estado: **preparado, sin ejecutar sobre el remoto**. Requiere autorización explícita antes de cualquier reescritura o push.

## 1. Situación verificada (solo lectura)

- Repositorio remoto: privado, una rama (`main`), 4 commits, sin etiquetas.
- `main` contiene 166 ficheros bajo `.hg/` (metadatos y caché de Mercurial). `.hgignore` y `.hgtags` también existen.
- El remoto es una instantánea anterior: no contiene portales, app móvil, E2E, Compose ni CI. Sí contiene `Backend/` (versión anterior), `Disenio/`, `Especificaciones/` y `README.md`.
- Búsqueda de secretos en el historial: sin coincidencias (control positivo validado). Las coincidencias del árbol de trabajo nuevo son placeholders o literales de prueba (ver sección 4).
- Autoría: una identidad en los 4 commits, con correo personal no reservado.
- No se ha podido inspeccionar el contenido comprimido de `.hg/store` (revlogs). **No se considera concluyente** el escaneo de `.hg/`: contiene datos de revisiones antiguas que no son visibles con `git grep`. Por eso `.hg/` se excluye por completo.

## 2. Estrategia elegida

Reutilizar el repositorio existente, preservando issues y documentación académica, sin publicar el historial con `.hg/`:

1. **Copia de trabajo saneada (hecho, local)**: `%LOCALAPPDATA%\opencode\almafuerte-saneamiento\work`. Se eliminó `.hg*` de todos los commits con `filter-branch` (solo en la copia). Verificado: 4 commits, 0 rutas `.hg` alcanzables.
2. **Rama nueva `portfolio/v1`** desde la historia saneada. Contiene el proyecto actual (460 ficheros), la documentación académica (`Disenio/`, `Especificaciones/`) sin cambios, y la eliminación de 6 ficheros obsoletos: `.idea/` (configuración de IDE, ya ignorada) y `Backend/.../entity/Voto.java` y `repository/VotoRepository.java` (sin referencias en el código actual).
3. **`main` no se toca** en esta fase.

### Limitación importante

Publicar `portfolio/v1` **no elimina `.hg/` de `main`**. Mientras `main` conserve el historial original, los datos de `.hg/` siguen accesibles para quien tenga acceso al repositorio. Hay dos opciones y deben decidirse con autorización explícita:

- **A (recomendada si se acepta el riesgo residual):** publicar `portfolio/v1` y marcarla como rama por defecto. `main` queda como archivo histórico. Sin reescritura.
- **B (saneamiento completo):** reescribir `main` con la historia saneada. Requiere force push a `main`, invalida los SHA referenciados en issues y PR, obliga a todos los colaboradores a reclonar y no borra copias en caché de GitHub (para eso, solicitud a soporte de GitHub si hubiera datos sensibles).

## 3. Autoría y correos

- Los commits conservan autor y fecha. La reescritura de `.hg/` no cambia la autoría.
- El correo actual es personal. Opciones:
  1. Mantenerlo (sin cambios).
  2. Sustituirlo por el correo `noreply` de GitHub de la cuenta (`ID+usuario@users.noreply.github.com`). Requiere que la persona autora lo confirme; **no se hace automáticamente**, porque cambiarlo sin confirmación podría desvincular los commits de su cuenta.
- Con la opción 2 se usaría `git filter-branch --env-filter` en la copia de trabajo, dentro de la misma reescritura de la sección 2.B, o un `.mailmap` (solo cambia la visualización, no los commits).

## 4. Verificación de secretos y archivos (copia saneada)

- Índice (460 ficheros): 12 coincidencias de patrón, todas revisadas: 4 contraseñas de demostración en `.env.example`, 1 secreto de prueba en `application-test.properties`, 4 literales de prueba en E2E y 1 llamada de código (`obtenerTokenSesion()`). **Ningún valor real.**
- Correos no reservados en el índice: 2 coincidencias, ambas dominios de ejemplo en texto de ayuda (`dominio.tld`, `correo.com`).
- Excluidos del índice: `.env`, `target/`, `node_modules/`, `dist/`, reportes de Playwright, `.idea/`, vídeos (`docs/media/video/*.mp4`, por tamaño: 54 MB).
- Pendiente: añadir `.gitattributes` (`* text=auto eol=lf`) para evitar avisos de CRLF/LF en Windows.

## 5. Respaldo y recuperación

Creados y verificados (`git bundle verify`):

- `backup\original-espejo-sin-sanear.bundle` (historial original completo, 135 KB).
- `backup\saneado-main-y-portfolio.bundle` (historia saneada y rama `portfolio/v1` local).

Recuperación del original:

```powershell
git clone "<ruta>\original-espejo-sin-sanear.bundle" recuperado
```

## 6. Comandos para publicar (requieren autorización)

Publicación de la rama nueva (opción A, sin reescritura):

```bash
git -C work push -u origin portfolio/v1
```

Cambio de rama por defecto: en GitHub, *Settings → Branches → Default branch* (acción manual de la persona propietaria).

Opción B (solo con autorización explícita y coordinación):

```bash
git -C work push --force-with-lease origin main
```

No ejecutar `--force` sin lease ni sin autorización por escrito.

## 7. Comprobaciones tras publicar

```bash
git clone --mirror <url> verificacion.git
git -C verificacion.git log --all --oneline -- .hg       # esperado: vacío en portfolio/v1
git -C verificacion.git grep -l "<patrón>" portfolio/v1  # esperado: sin secretos
```

En la opción A, `main` seguirá mostrando `.hg/`: documentarlo en el README de contribución.

## 8. Bloqueantes para publicar

1. Decisión A o B (sección 2) con autorización explícita.
2. Decisión sobre el correo de autoría (sección 3).
3. Licencia y autoría grupal: pendientes de confirmar por el equipo.
4. Workflows de CI no ejecutados en GitHub.

## 9. Decisión final y procedimiento (opción B)

Decidido por el equipo: **opción B** (reescribir main con la historia saneada) y publicación autorizada. Autoría: se conservan las identidades de los commits; no se cambian correos de terceros sin autorización. Licencia: no hay licencia open source general; se conservan las licencias de terceros (\AppMovil/LICENSE\, MIT de Expo).

Remoto verificado (solo lectura, \git ls-remote\): únicamente \efs/heads/main\ = \114e66eba235911bcd66aca97dfe0aba8df1b33\. No hay ramas, etiquetas ni referencias \efs/pull/*\ visibles con esta cuenta. Las copias en caché de GitHub no se pueden eliminar sin soporte; el historial con \.hg/\ queda accesible solo a quien ya lo haya clonado.

Procedimiento (comandos exactos en la sección 10). Antes de cualquier push: bundles verificados, identidad local confirmada, \.hg\ ausente en todos los commits, y revisión humana del diff.