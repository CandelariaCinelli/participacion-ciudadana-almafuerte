# Accesibilidad — login ciudadano y votación

**Fecha de prueba:** 2026-11-07. Alcance automatizado: frontend ciudadano, Chromium, axe-core. No equivale a auditoría WCAG completa.

## Defectos confirmados y cambios

| Defecto observado en código antes del cambio | Evidencia / corrección |
|---|---|
| Los labels de correo/contraseña no se asociaban a sus inputs. | Se añadieron `htmlFor` e `id`; Playwright verifica `getByLabel` en [LoginCiudadano.tsx](../../Frontend/FrontCiud/src/components/LoginCiudadano.tsx). |
| El error de login no tenía rol de anuncio y el éxito no era una región de estado. | Error ahora usa `role="alert"` y `aria-describedby`; éxito usa `role="status"`. Test envía 401 mock y comprueba el anuncio. |
| Contraste insuficiente en estilos inline anteriores. | Medición de luminancia: blanco/#91b02b = 2,49:1; #dc3636/#dcc7c7 = 2,82:1; anillo #78b99d/blanco = 2,28:1; borde #cbd5e0/blanco = 1,49:1. Nuevos valores: blanco/#216d4d = 6,25:1; #8b2722/#fff0ee = 7,86:1; anillo #216d4d/blanco = 6,25:1; borde #64748b/blanco = 4,76:1. |
| Nombre accesible de una tarjeta anulaba el texto visible y axe encontró `label-content-name-mismatch`. | Se quitó el `aria-label` redundante de la tarjeta; se conserva el título y el texto visible en el nombre derivado del contenido. |
| Acciones de votar carecían de agrupación semántica. | El contenedor de “A favor”/“En contra” ahora es `role="group"` con nombre accesible “Votar”. |

Los botones ciudadanos de voto usan texto visible y nombres accesibles; el test calcula contraste de texto en los estados hover, recorre el orden A favor → En contra y activa A favor con Enter. El test también mide contraste de borde de input y anillo de foco. El estilo global de `:focus-visible` ahora tiene anillo de 3 px verde oscuro.

## Pruebas automáticas verificadas

La suite `e2e/tests/accesibilidad.spec.ts` analiza con axe tags WCAG 2.0 A/AA, WCAG 2.1 A/AA y WCAG 2.2 AA:

- landing ciudadana;
- login ciudadano: labels, axe y overflow;
- error login y foco/orden de tabulación;
- diálogo de propuesta: axe, grupo y controles de voto, navegación por teclado;
- portal auditor (test existente);
- ruta administrativa protegida (test existente; no es prueba de autorización backend).

Los tamaños probados para login y diálogo de votación son 375, 767, 768 y 1024 px. En los cuatro, `document.documentElement.scrollWidth <= viewport width`. Resultado final: 6 tests de accesibilidad dentro de 33 Playwright; 33/33 aprobaron. Reporte HTML fechado: `qa/evidence/2026-11-07/playwright-ui-final/html/index.html`.

La prueba axe del diálogo usa respuestas mock para poblar propuesta/resultados y no representa un E2E real. El reporte no detectó violaciones en las pantallas analizadas; no permite afirmar que todos los componentes o criterios WCAG estén libres de defectos.

## Pendiente de comprobación humana

- NVDA y/o JAWS con versión de navegador anotada: lectura de labels, errores, cambios de estado, diálogo y resultados.
- Recorrido completo del portal ciudadano solo con teclado, incluyendo cierre/retorno al modal y foco tras publicar.
- Criterios visuales no automatizables, zoom/reflow, contraste de estados hover/disabled en todos los componentes y revisión en dispositivos reales.
- Revisión manual de contraste en otros portales; la suite actual no cubre toda la UI administrativa ni auditora.
