> Procedimiento vigente: docs/qa/SANEAMIENTO_HISTORIAL.md (opción B). Este documento se conserva como referencia de la copia de trabajo.

# Integración de la copia limpia con el repositorio GitHub

Objetivo: añadir la copia limpia a `https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte` en una rama nueva `portfolio/v1`, sin reescribir historial, sin tocar `main`, y sin afectar issues (los issues viven en GitHub, no en git; un push de rama no los modifica).

Ejecutar estos comandos manualmente y revisar cada paso. Ningún comando se ha ejecutado en esta etapa.

## 1. Comprobaciones previas en el remoto (solo lectura)

```bash
git clone --no-checkout https://github.com/CandelariaCinelli/participacion-ciudadana-almafuerte.git ../almafuerte-remoto
cd ../almafuerte-remoto
git branch -a
git log --all --oneline -- .hg | head        # ¿hay historia de .hg/? Si aparece, ver bloqueantes
git rev-list --all --objects | grep -E '\.hg(/|$)' | head
git ls-tree -r origin/main --name-only | grep -E '(^|/)\.hg/' | head
```

Si alguna búsqueda de `.hg` devuelve resultados, **no publicar hasta decidir** cómo tratar ese historial (ver `docs/qa/ESTADO_PORTFOLIO.md`, sección de bloqueantes).

## 2. Rama nueva desde la base actual

```bash
git fetch origin
git checkout -b portfolio/v1 origin/main
```

Usar la rama base que corresponda si no es `main`.

## 3. Copiar la copia limpia sin artefactos (sin `/MIR`)

Usar copia sin borrado para no eliminar documentación existente en el remoto:

```powershell
robocopy "C:\Users\Usuario\AlmaVota-Portfolio" "C:\ruta\almafuerte-remoto" /E /XD node_modules target dist .git .hg playwright-report playwright-report-real .expo .vite coverage /XF .env *.log
```

Revisar después con `git status` y `git diff --stat`. Si un archivo del remoto se sobrescribe y tiene contenido propio (por ejemplo documentación previa), resolverlo manualmente antes de confirmar.

## 4. Revisión antes de confirmar

```bash
git status --short
git diff --stat
git ls-files | grep -E '(^|/)(\.env$|target/|node_modules/|dist/)' && echo "REVISAR: artefactos versionados"
```

Debe mostrar cero coincidencias en el último comando.

## 5. Commit y push de la rama nueva

```bash
git add -A
git commit -m "Versión de portfolio: backend, portales, app móvil, E2E y CI"
git push -u origin portfolio/v1
```

No usar `--force`. No modificar `main`.

## 6. Pull request (opcional, decisión del equipo)

Abrir una PR desde `portfolio/v1` hacia la rama base solo después de revisar el diff. Los issues existentes se enlazan en la descripción de la PR si corresponde; no se cierran automáticamente salvo que la PR lo indique.

## Qué no debe publicarse

`.env` (con secretos reales), `target/`, `node_modules/`, `dist/`, reportes de Playwright, bases de datos locales, y cualquier carpeta `.hg/`.
