import { test, expect } from '@playwright/test';
import { AutenticacionPage, crearTokenPrueba } from '../pages/autenticacion.page';

test('ingreso ciudadano desde el sitio público deriva al frontend ciudadano', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.ingresarEnFrontAdmin('CIUDADANO');
  await expect(page).toHaveURL(/localhost:5174\/#sesion=/);
  await expect(page.getByRole('heading', { name: 'Propuestas y debates' })).toBeVisible();
});

test('ingreso administrador abre únicamente el panel protegido', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.ingresarEnFrontAdmin('ADMINISTRADOR');
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/admin$/);
  await expect(page.getByRole('heading', { name: 'Panel de control' })).toBeVisible();
});

test('el portal administrativo solo ofrece inicio de sesión y no registro público', async ({ page }) => {
  await page.goto('http://127.0.0.1:5173');
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/login$/);
  await expect(page.getByRole('heading', { name: 'Iniciar sesión' })).toBeVisible();
  await expect(page.getByRole('link', { name: /registr/i })).toHaveCount(0);
  await page.goto('http://127.0.0.1:5173/registro');
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/login$/);
});

test('FrontAdmin combina la búsqueda de título con el filtro de estado', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('ADMINISTRADOR');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [
      { idPropuesta: 81, titulo: 'Parque Central', descripcion: 'Espacio verde', estado: 'EN_PROGRESO', categoria: 'GENERAL', imagenes: [] },
      { idPropuesta: 82, titulo: 'Parque Iluminado', descripcion: 'Iluminación', estado: 'PENDIENTE', categoria: 'SALUD', imagenes: [] },
    ],
  }));
  await page.goto('http://127.0.0.1:5173/login');
  await page.getByPlaceholder('Correo electrónico').fill('qa@example.test');
  await page.getByPlaceholder('Contraseña').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await expect(page.getByRole('heading', { name: 'Panel de control' })).toBeVisible();

  await page.getByLabel('Buscar por nombre o título').fill('pARq');
  await expect(page.getByRole('button', { name: 'Parque Central', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Parque Iluminado', exact: true })).toBeVisible();
  await page.getByLabel('Estado de propuesta').selectOption('PENDIENTE');
  await expect(page.getByRole('button', { name: 'Parque Central', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Parque Iluminado', exact: true })).toBeVisible();
  await page.getByLabel('Buscar por nombre o título').fill('jardin');
  await expect(page.getByText('No hay propuestas que coincidan con la búsqueda y los filtros.')).toBeVisible();
});

test('FrontAdmin elimina propuestas con el JWT administrativo sin cerrar la sesión', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  const token = await autenticacion.prepararServicios('ADMINISTRADOR');
  let eliminada = false;
  let authorizationDelete: string | undefined;
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: eliminada ? [] : [
      { idPropuesta: 83, titulo: 'Propuesta a eliminar', descripcion: 'Descripción', estado: 'PENDIENTE', imagenes: [] },
    ],
  }));
  await page.route('**/propuestas/eliminar/83', async (ruta) => {
    authorizationDelete = ruta.request().headers().authorization;
    eliminada = true;
    await ruta.fulfill({ status: 200, contentType: 'text/plain', body: 'Propuesta eliminada con éxito' });
  });
  await page.goto('http://127.0.0.1:5173/login');
  await page.getByPlaceholder('Correo electrónico').fill('qa@example.test');
  await page.getByPlaceholder('Contraseña').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await expect(page.getByRole('button', { name: 'Eliminar Propuesta a eliminar' })).toBeVisible();

  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'Eliminar Propuesta a eliminar' }).click();

  await expect(page.getByText('No hay propuestas registradas.')).toBeVisible();
  await expect(page.getByText('La iniciativa se eliminó correctamente.')).toBeVisible();
  expect(authorizationDelete).toBe(`Bearer ${token}`);
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBe(token);
  await expect(page.getByRole('heading', { name: 'Panel de control' })).toBeVisible();
});

test('FrontAdmin permite quitar y agregar imágenes al editar y conserva los adjuntos', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  const token = await autenticacion.prepararServicios('ADMINISTRADOR');
  let propuestaActual = {
    idPropuesta: 84,
    titulo: 'Propuesta con imágenes',
    descripcion: 'Descripción',
    estado: 'PENDIENTE',
    categoria: 'GENERAL',
    imagenes: ['/imagenes/existente.png'],
    adjuntos: [{
      idAdjunto: 7,
      nombreArchivo: 'acta.pdf',
      tipoMime: 'application/pdf',
      tamanoBytes: 128,
      urlDescarga: '/propuestas/84/adjuntos/7',
    }],
  };
  let imagenesGuardadas: string[] | undefined;
  let authorizationImagenes: string | undefined;
  let authorizationEdicion: string | undefined;

  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({ json: [propuestaActual] }));
  await page.route('**/imagenes', async (ruta) => {
    authorizationImagenes = ruta.request().headers().authorization;
    await ruta.fulfill({ json: ['/imagenes/nueva.png'] });
  });
  await page.route('**/propuestas/editar/84', async (ruta) => {
    authorizationEdicion = ruta.request().headers().authorization;
    const cambios = ruta.request().postDataJSON() as { imagenes: string[] };
    imagenesGuardadas = cambios.imagenes;
    propuestaActual = { ...propuestaActual, ...cambios };
    await ruta.fulfill({ status: 200, contentType: 'text/plain', body: 'Propuesta editada con éxito' });
  });
  await page.route('**/imagenes/existente.png', (ruta) => ruta.fulfill({
    status: 200,
    contentType: 'image/png',
    body: Buffer.from('imagen de prueba'),
  }));

  await page.goto('http://127.0.0.1:5173/login');
  await page.getByPlaceholder('Correo electrónico').fill('qa@example.test');
  await page.getByPlaceholder('Contraseña').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await page.getByRole('button', { name: 'Editar Propuesta con imágenes' }).click();
  await expect(page.getByRole('link', { name: 'acta.pdf' })).toBeVisible();
  await page.getByRole('button', { name: 'Quitar imagen 1' }).click();
  await page.locator('#imagenes-propuesta').setInputFiles({
    name: 'nueva.png',
    mimeType: 'image/png',
    buffer: Buffer.from('nueva imagen de prueba'),
  });
  await page.getByRole('button', { name: 'Guardar cambios' }).click();

  await expect(page.getByText('La propuesta se actualizó correctamente.')).toBeVisible();
  expect(imagenesGuardadas).toEqual(['/imagenes/nueva.png']);
  expect(authorizationImagenes).toBe(`Bearer ${token}`);
  expect(authorizationEdicion).toBe(`Bearer ${token}`);
  await expect(page.getByRole('heading', { name: 'Panel de control' })).toBeVisible();
});

test('FrontAuditor combina la búsqueda de título con el filtro de estado', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('AUDITOR');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [
      { idPropuesta: 91, titulo: 'Parque Central', descripcion: 'Espacio verde', estado: 'EN_PROGRESO', categoria: 'GENERAL', imagenes: [] },
      { idPropuesta: 92, titulo: 'Parque Iluminado', descripcion: 'Iluminación', estado: 'PENDIENTE', categoria: 'SALUD', imagenes: [] },
    ],
  }));
  await page.goto('http://127.0.0.1:5175');
  await page.locator('input[name="email"]').fill('qa@example.test');
  await page.locator('input[name="password"]').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Iniciar Sesión' }).click();
  await expect(page.getByRole('heading', { name: 'Resultados y trazabilidad' })).toBeVisible();

  await page.getByLabel('Buscar propuestas por nombre o título').fill('pARq');
  await expect(page.getByRole('button').filter({ hasText: 'Parque Central' })).toBeVisible();
  await expect(page.getByRole('button').filter({ hasText: 'Parque Iluminado' })).toBeVisible();
  await page.getByLabel('Estado de propuesta').selectOption('PENDIENTE');
  await expect(page.getByRole('button').filter({ hasText: 'Parque Central' })).toHaveCount(0);
  await expect(page.getByRole('button').filter({ hasText: 'Parque Iluminado' })).toBeVisible();
  await page.getByLabel('Buscar propuestas por nombre o título').fill('jardin');
  await expect(page.getByText('No hay propuestas que coincidan con la búsqueda y los filtros.')).toBeVisible();
});

test('etiquetas de estado de propuestas y debates mantienen altura uniforme, alineación y colores en desktop y móvil', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('AUDITOR');
  const estados = ['PENDIENTE', 'EN_PROGRESO', 'TERMINADO'];
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: estados.map((estado, indice) => ({
      idPropuesta: 101 + indice,
      titulo: `Propuesta ${estado}`,
      descripcion: 'Descripción',
      estado,
      imagenes: [],
    })),
  }));
  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({
    json: estados.map((estado, indice) => ({
      idDebate: 201 + indice,
      titulo: `Debate ${estado}`,
      descripcion: 'Descripción',
      estado,
      imagenes: [],
    })),
  }));
  await page.goto('http://127.0.0.1:5175');
  await page.locator('input[name="email"]').fill('qa@example.test');
  await page.locator('input[name="password"]').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Iniciar Sesión' }).click();
  await expect(page.getByRole('heading', { name: 'Resultados y trazabilidad' })).toBeVisible();

  const selectoresTarjetas = [
    '.panel-propuestas-auditoria .fila > .estado',
    '.panel-debates-auditoria .fila > .estado',
  ];
  const colores = {
    PENDIENTE: ['rgb(255, 248, 214)', 'rgb(114, 88, 0)'],
    EN_PROGRESO: ['rgb(223, 243, 230)', 'rgb(20, 91, 58)'],
    TERMINADO: ['rgb(231, 236, 239)', 'rgb(75, 88, 96)'],
  };

  for (const viewport of [{ width: 1280, height: 900 }, { width: 768, height: 1024 }, { width: 390, height: 844 }]) {
    await page.setViewportSize(viewport);
    for (const selector of selectoresTarjetas) {
      const etiquetas = page.locator(selector);
      await expect(etiquetas).toHaveCount(3);
      const medidas = await etiquetas.evaluateAll((elementos) => elementos.map((elemento) => {
        const estilo = getComputedStyle(elemento);
        const caja = elemento.getBoundingClientRect();
        const cajaFila = elemento.parentElement!.getBoundingClientRect();
        return {
          texto: elemento.textContent?.trim().replaceAll(' ', '_'),
          display: estilo.display,
          alignItems: estilo.alignItems,
          justifyContent: estilo.justifyContent,
          whiteSpace: estilo.whiteSpace,
          width: caja.width,
          height: caja.height,
          recortada: elemento.scrollWidth > elemento.clientWidth,
          rightGap: cajaFila.right - caja.right,
          backgroundColor: estilo.backgroundColor,
          color: estilo.color,
          withinRow: caja.left >= cajaFila.left && caja.right <= cajaFila.right,
        };
      }));

      // Diseño vigente: etiqueta de ancho ajustado al texto y altura uniforme entre estados.
      expect(new Set(medidas.map(({ height }) => height)).size).toBe(1);
      for (const [indice, medida] of medidas.entries()) {
        expect(medida.height).toBeGreaterThanOrEqual(24);
        expect(medida.width).toBeGreaterThan(60);
        expect(medida.recortada).toBe(false);
        // .estado es inline-flex, pero como ítem de .fila (flex) el valor computado es "flex".
        expect(medida.display).toBe('flex');
        expect(medida.alignItems).toBe('center');
        expect(medida.whiteSpace).toBe('nowrap');
        expect(medida.withinRow).toBe(true);
        expect(medida.rightGap).toBeGreaterThan(0);
        expect(medida.rightGap).toBeLessThan(12);
        expect([medida.backgroundColor, medida.color]).toEqual(colores[estados[indice] as keyof typeof colores]);
      }
    }
  }
});

test('ingreso auditor deriva al portal de auditoría', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.ingresarEnFrontAdmin('AUDITOR');
  await expect(page).toHaveURL(/localhost:5175\/#sesion=/);
  await expect(page.getByRole('heading', { name: 'Resultados y trazabilidad' })).toBeVisible();
});

test('una cuenta ciudadana no puede abrir la ruta administrativa', async ({ page }) => {
  const token = crearTokenPrueba('CIUDADANO');
  await page.addInitScript((sesion) => localStorage.setItem('almavota_token', sesion), token);
  await page.goto('http://127.0.0.1:5173/admin');
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/admin$/);
  await expect(page.getByRole('alert')).toContainText('No tenés permisos');
  await expect(page.getByRole('link', { name: 'Ir al portal ciudadano' })).toHaveAttribute('href', /5174\/#sesion=/);
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBe(token);
});

test('una ruta administrativa sin sesión lleva al login con un mensaje claro', async ({ page }) => {
  await page.goto('http://127.0.0.1:5173/admin');
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/login$/);
  await expect(page.getByText('Iniciá sesión para acceder a esta sección.')).toBeVisible();
});

test('un token vencido localmente se limpia y no abre el panel', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  const tokenVencido = crearTokenPrueba('CIUDADANO', 'qa@example.test', Math.floor(Date.now() / 1000) - 60);
  await page.addInitScript((sesion) => localStorage.setItem('almavota_token', sesion), tokenVencido);
  await page.goto('http://127.0.0.1:5174');
  await expect(page.getByRole('heading', { name: 'Ingresar a AlmaVota' })).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Tu sesión expiró');
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBeNull();
});

test('un 401 del API elimina el token y devuelve a la pantalla de ingreso', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  const token = await autenticacion.prepararServicios('CIUDADANO');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({ status: 401 }));
  await page.addInitScript((sesion) => localStorage.setItem('almavota_token', sesion), token);
  await page.goto('http://127.0.0.1:5174');
  await expect(page.getByRole('heading', { name: 'Ingresar a AlmaVota' })).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Tu sesión expiró');
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBeNull();
});

test('logo ciudadano vuelve al panel sin borrar la sesión', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  const token = await autenticacion.prepararServicios('CIUDADANO');
  await page.addInitScript((sesion) => localStorage.setItem('almavota_token', sesion), token);
  await page.goto('http://127.0.0.1:5174');
  await expect(page.getByRole('heading', { name: 'Propuestas y debates' })).toBeVisible();
  await page.getByRole('link', { name: 'AlmaVota - Inicio' }).click();
  await expect(page.getByRole('heading', { name: 'Propuestas y debates' })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBe(token);
});

test('logo administrador vuelve al inicio y mantiene la sesión', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.ingresarEnFrontAdmin('ADMINISTRADOR');
  const token = await page.evaluate(() => localStorage.getItem('almavota_token'));
  await page.getByRole('link', { name: 'AlmaVota - Inicio' }).click();
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/admin$/);
  await expect(page.getByRole('heading', { name: 'Panel de control' })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBe(token);
});

test('logo auditor vuelve al portal y mantiene la sesión', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.ingresarComoAuditor();
  const token = await page.evaluate(() => localStorage.getItem('almavota_token'));
  await page.getByRole('link', { name: 'AlmaVota - Inicio' }).click();
  await expect(page.getByRole('heading', { name: 'Resultados y trazabilidad' })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBe(token);
});
