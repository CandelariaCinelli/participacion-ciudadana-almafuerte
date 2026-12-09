import { test, expect, type Page } from '@playwright/test';
import { ParticipacionPage } from '../pages/participacion.page';
import { AutenticacionPage } from '../pages/autenticacion.page';

test('ciudadanía completa y valida el formulario de creación de propuestas', async ({ page }) => {
  const participacion = new ParticipacionPage(page);
  await participacion.iniciarSesion();
  await participacion.abrirCrearPropuesta();

  const formulario = page.locator('form.formulario-iniciativa').filter({ hasText: 'Presentar una propuesta' });
  const titulo = formulario.locator('#titulo-propuesta');
  const descripcion = formulario.locator('#descripcion-propuesta');
  await expect(titulo).toHaveAttribute('maxlength', '120');
  await expect(descripcion).toHaveAttribute('maxlength', '2000');

  let propuestaEnviada: Record<string, unknown> | undefined;
  await page.route('**/propuestas/crear', async (ruta) => {
    propuestaEnviada = ruta.request().postDataJSON() as Record<string, unknown>;
    await ruta.fulfill({ status: 200, contentType: 'text/plain', body: 'Propuesta creada con éxito' });
  });


  await formulario.getByRole('button', { name: /Enviar para revisión/ }).click();
  expect(await formulario.evaluate((formularioHtml: HTMLFormElement) => formularioHtml.checkValidity())).toBe(false);
  expect(propuestaEnviada).toBeUndefined();

  await titulo.pressSequentially('P'.repeat(121));
  expect((await titulo.inputValue()).length).toBe(120);
  await formulario.locator('#categoria-propuesta').selectOption('SALUD');
  await descripcion.fill('Descripción de prueba para una iniciativa ciudadana.');
  await formulario.getByRole('button', { name: /Enviar para revisión/ }).click();

  await expect(formulario.getByRole('status')).toHaveText('La propuesta se envió para revisión.');
  expect(propuestaEnviada).toMatchObject({ categoria: 'SALUD' });
  expect(propuestaEnviada).not.toHaveProperty('estado');
  expect(propuestaEnviada?.titulo).toHaveLength(120);
});

test('una visita consulta resultados agregados sin sesión y necesita ingresar para votar', async ({ page }) => {
  let authorization: string | undefined;
  await page.route('http://localhost:8080/**', (ruta) => ruta.fulfill({ status: 503, body: 'API de prueba sin mock' }));
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [{ idPropuesta: 66, titulo: 'Plaza accesible', descripcion: 'Mejoras para la plaza', estado: 'EN_PROGRESO', imagenes: [] }],
  }));
  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/resultados/propuestas/66', async (ruta) => {
    authorization = ruta.request().headers().authorization;
    await ruta.fulfill({
      json: {
        idContenido: 66,
        tipoContenido: 'PROPUESTA',
        titulo: 'Plaza accesible',
        totalVotos: 4,
        resultados: [
          { voto: 'A_FAVOR', cantidadVotos: 3, porcentaje: 75 },
          { voto: 'EN_CONTRA', cantidadVotos: 1, porcentaje: 25 },
        ],
      },
    });
  });

  await page.goto('http://127.0.0.1:5174');
  await page.getByRole('button', { name: /Plaza accesible/ }).click();
  const dialogo = page.getByRole('dialog');
  await expect(dialogo.getByText('3 · 75.0%')).toBeVisible();
  await expect(dialogo.getByText('1 · 25.0%')).toBeVisible();
  expect(authorization).toBeUndefined();
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBeNull();

  await expect(dialogo.getByRole('button', { name: 'A favor' })).toBeDisabled();
  await dialogo.getByRole('button', { name: 'Iniciar sesión para votar' }).click();
});

test('los botones de creación distinguen propuesta y debate y piden login al visitante', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.goto('http://127.0.0.1:5174');
  await page.getByRole('button', { name: 'Crear debate' }).first().click();
  await expect(page.getByRole('heading', { name: 'Ingresar a AlmaVota' })).toBeVisible();
  await expect(page.getByRole('alert')).toContainText('Iniciá sesión como ciudadano para crear un debate');

  await page.locator('input[name="email"]').fill('qa@example.test');
  await page.locator('input[name="password"]').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Iniciar Sesión' }).click();
  await expect(page.getByRole('heading', { name: 'Compartí una iniciativa' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Iniciar un debate' })).toBeVisible();
});

test('la búsqueda parcial y el filtro de estado se combinan localmente', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [
      { idPropuesta: 71, titulo: 'Plaza central', descripcion: 'Mejoras', estado: 'EN_PROGRESO', imagenes: [] },
      { idPropuesta: 72, titulo: 'Plan de luminarias', descripcion: 'Iluminación', estado: 'PENDIENTE', imagenes: [] },
    ],
  }));
  await page.goto('http://127.0.0.1:5174');
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await page.locator('input[name="email"]').fill('qa@example.test');
  await page.locator('input[name="password"]').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Iniciar Sesión' }).click();

  await page.getByLabel('Buscar propuestas por título').fill('cEn');
  await expect(page.getByRole('button', { name: /Plaza central/ })).toBeVisible();
  await expect(page.getByRole('button', { name: /Plan de luminarias/ })).toHaveCount(0);
  await page.getByLabel('Estado de propuesta').selectOption('PENDIENTE');
  await expect(page.getByText('No hay propuestas que coincidan con la búsqueda y los filtros.')).toBeVisible();
});

test('el filtro de participación separa propuestas y debates con el mismo ID y se combina con otros filtros', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [
      { idPropuesta: 5, titulo: 'Propuesta votada', descripcion: 'Descripción', estado: 'EN_PROGRESO', categoria: 'SALUD', imagenes: [] },
      { idPropuesta: 6, titulo: 'Propuesta sin votar', descripcion: 'Descripción', estado: 'EN_PROGRESO', categoria: 'GENERAL', imagenes: [] },
    ],
  }));
  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({
    json: [
      { idDebate: 5, titulo: 'Debate sin votar', descripcion: 'Descripción', estado: 'EN_PROGRESO', imagenes: [] },
      { idDebate: 6, titulo: 'Debate votado', descripcion: 'Descripción', estado: 'EN_PROGRESO', imagenes: [] },
    ],
  }));
  await page.route('**/ciudadanos/mia', (ruta) => ruta.fulfill({
    json: { estadoVerificacion: 'VERIFICADO', fechaRegistro: '2026-10-20T10:00:00Z', fechaResolucion: '2026-10-21T10:00:00Z' },
  }));
  // Propuesta 5 y debate 6 votados: los IDs 5 y 6 existen en ambos tipos de contenido.
  await page.route('**/participaciones/mias', (ruta) => ruta.fulfill({
    json: [
      { tipoContenido: 'PROPUESTA', idContenido: 5, titulo: 'Propuesta votada', categoria: 'SALUD', fechaParticipacion: '2026-10-23T12:00:00Z', estado: 'EN_PROGRESO' },
      { tipoContenido: 'DEBATE', idContenido: 6, titulo: 'Debate votado', categoria: null, fechaParticipacion: '2026-10-23T13:00:00Z', estado: 'EN_PROGRESO' },
    ],
  }));
  const participacion = new ParticipacionPage(page);
  await participacion.iniciarSesion(true);

  const tarjeta = (titulo: string) => page.locator('.tarjeta-contenido').filter({
    has: page.getByRole('heading', { name: titulo }),
  });
  const comprobarVotadas = async () => {
    await page.getByLabel('Mis propuestas').selectOption('VOTADAS');
    await expect(tarjeta('Propuesta votada')).toBeVisible();
    await expect(tarjeta('Debate votado')).toBeVisible();
    await expect(tarjeta('Propuesta sin votar')).toHaveCount(0);
    await expect(tarjeta('Debate sin votar')).toHaveCount(0);
    await expect(page.getByText('Todavía no votaste')).toHaveCount(0);
  };

  await expect(tarjeta('Debate sin votar')).toBeVisible();
  await comprobarVotadas();

  await page.getByLabel('Mis propuestas').selectOption('PENDIENTES');
  await expect(tarjeta('Propuesta sin votar')).toBeVisible();
  await expect(tarjeta('Debate sin votar')).toBeVisible();
  await expect(tarjeta('Propuesta votada')).toHaveCount(0);
  await expect(tarjeta('Debate votado')).toHaveCount(0);
  await expect(page.getByText('Ya votaste', { exact: true })).toHaveCount(0);

  await page.getByLabel('Mis propuestas').selectOption('TODAS');
  await expect(page.locator('.tarjeta-contenido')).toHaveCount(4);

  // Combinación con el título y la categoría.
  await page.getByLabel('Mis propuestas').selectOption('VOTADAS');
  await page.getByLabel('Buscar propuestas por título').fill('debate');
  await expect(tarjeta('Debate votado')).toBeVisible();
  await expect(tarjeta('Propuesta votada')).toHaveCount(0);
  await page.getByLabel('Buscar propuestas por título').fill('');
  await page.getByLabel('Filtrar propuestas por categoría').selectOption('SALUD');
  await expect(tarjeta('Propuesta votada')).toBeVisible();
  await expect(tarjeta('Propuesta sin votar')).toHaveCount(0);
  await page.getByLabel('Filtrar propuestas por categoría').selectOption('TODAS');

  // El filtro se conserva coherente después de recargar.
  await page.reload();
  await expect(tarjeta('Debate sin votar')).toBeVisible();
  await comprobarVotadas();
});

test('vota una propuesta, la ve en «Mis votaciones» sin la opción elegida y no puede repetir el voto', async ({ page }) => {
  const participaciones: Array<Record<string, unknown>> = [];
  const cuerposVoto: Array<Record<string, unknown>> = [];
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');

  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [{
      idPropuesta: 11,
      titulo: 'Plaza principal',
      descripcion: 'Proyecto de remodelación de la Plaza principal del centro de Alma Fuerte',
      categoria: 'MEDIO_AMBIENTE',
      estado: 'EN_PROGRESO',
      imagenes: [],
    }],
  }));
  await page.route('**/comentarios/contenido**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/propuestas/11/historial', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/ciudadanos/mia', (ruta) => ruta.fulfill({
    json: { estadoVerificacion: 'VERIFICADO', fechaRegistro: '2026-10-20T10:00:00Z', fechaResolucion: '2026-10-21T10:00:00Z' },
  }));
  await page.route('**/participaciones/mias', (ruta) => ruta.fulfill({ json: participaciones }));
  await page.route('**/votos/propuesta', async (ruta) => {
    const cuerpo = ruta.request().postDataJSON() as Record<string, unknown>;
    cuerposVoto.push(cuerpo);
    if (participaciones.length) {
      await ruta.fulfill({ status: 409, contentType: 'application/json', body: '{}' });
      return;
    }
    participaciones.push({
      tipoContenido: 'PROPUESTA',
      idContenido: 11,
      titulo: 'Plaza principal',
      categoria: 'MEDIO_AMBIENTE',
      fechaParticipacion: '2026-10-23T12:00:00Z',
      estado: 'EN_PROGRESO',
    });
    await ruta.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ mensaje: 'Tu participación fue registrada.' }) });
  });

  const participacion = new ParticipacionPage(page);
  await participacion.iniciarSesion(true);
  let descargas = 0;
  page.on('download', () => { descargas += 1; });

  let dialogo = await participacion.abrirContenido('Plaza principal');
  await expect(dialogo.getByRole('button', { name: 'A favor' })).toBeEnabled();
  await dialogo.getByRole('button', { name: 'A favor' }).click();
  await expect(dialogo.getByText(/Tu participación quedó registrada/)).toBeVisible();
  expect(cuerposVoto).toEqual([{ idPropuesta: 11, voto: 'A_FAVOR' }]);
  await dialogo.getByRole('button', { name: 'Cerrar detalle' }).click();

  // Reabrir la propuesta: la participación ya figura y no se permite votar de nuevo.
  dialogo = await participacion.abrirContenido('Plaza principal');
  await expect(dialogo.getByText('Ya votaste esta propuesta. Tu elección es secreta.')).toBeVisible();
  await expect(dialogo.getByRole('button', { name: 'A favor' })).toBeDisabled();
  await expect(dialogo.getByRole('button', { name: 'En contra' })).toBeDisabled();
  expect(cuerposVoto).toHaveLength(1);
  await dialogo.getByRole('button', { name: 'Cerrar detalle' }).click();

  await verificarMisVotaciones(page);

  // El estado se conserva después de recargar la página.
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Propuestas y debates' })).toBeVisible();
  dialogo = await participacion.abrirContenido('Plaza principal');
  await expect(dialogo.getByRole('button', { name: 'A favor' })).toBeDisabled();
  await expect(dialogo.getByText('Ya votaste esta propuesta. Tu elección es secreta.')).toBeVisible();
  await dialogo.getByRole('button', { name: 'Cerrar detalle' }).click();
  await verificarMisVotaciones(page);

  expect(descargas).toBe(0);
  expect(cuerposVoto).toHaveLength(1);
});

test('vota un debate, lo ve en «Mis votaciones» sin la opción elegida y no puede repetir el voto', async ({ page }) => {
  const participaciones: Array<Record<string, unknown>> = [];
  const cuerposVoto: Array<Record<string, unknown>> = [];
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');

  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({
    json: [{ idDebate: 21, titulo: 'Movilidad urbana', descripcion: 'Debate sobre el transporte local', estado: 'EN_PROGRESO', imagenes: [] }],
  }));
  await page.route('**/comentarios/contenido**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/debates/21/historial', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/ciudadanos/mia', (ruta) => ruta.fulfill({
    json: { estadoVerificacion: 'VERIFICADO', fechaRegistro: '2026-10-20T10:00:00Z', fechaResolucion: '2026-10-21T10:00:00Z' },
  }));
  await page.route('**/participaciones/mias', (ruta) => ruta.fulfill({ json: participaciones }));
  await page.route('**/votos/debate', async (ruta) => {
    cuerposVoto.push(ruta.request().postDataJSON() as Record<string, unknown>);
    if (participaciones.length) {
      await ruta.fulfill({ status: 409, contentType: 'application/json', body: '{}' });
      return;
    }
    participaciones.push({
      tipoContenido: 'DEBATE',
      idContenido: 21,
      titulo: 'Movilidad urbana',
      categoria: null,
      fechaParticipacion: '2026-10-23T12:00:00Z',
      estado: 'EN_PROGRESO',
    });
    await ruta.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ mensaje: 'Tu participación fue registrada.' }) });
  });

  const participacion = new ParticipacionPage(page);
  await participacion.iniciarSesion(true);

  let dialogo = await participacion.abrirContenido('Movilidad urbana');
  await dialogo.getByRole('button', { name: 'En contra' }).click();
  await expect(dialogo.getByText(/Tu participación quedó registrada/)).toBeVisible();
  expect(cuerposVoto).toEqual([{ idDebate: 21, voto: 'EN_CONTRA' }]);
  await dialogo.getByRole('button', { name: 'Cerrar detalle' }).click();

  dialogo = await participacion.abrirContenido('Movilidad urbana');
  await expect(dialogo.getByText('Ya votaste este debate. Tu elección es secreta.')).toBeVisible();
  await expect(dialogo.getByRole('button', { name: 'A favor' })).toBeDisabled();
  await expect(dialogo.getByRole('button', { name: 'En contra' })).toBeDisabled();
  await dialogo.getByRole('button', { name: 'Cerrar detalle' }).click();

  await page.getByRole('button', { name: 'Mis votaciones' }).click();
  const seccion = page.locator('section[aria-labelledby="titulo-mis-votaciones"]');
  const tarjeta = seccion.getByRole('article').filter({ hasText: 'Movilidad urbana' });
  await expect(tarjeta.getByText('Debate', { exact: true })).toBeVisible();
  await expect(tarjeta.getByText(/Participación registrada · .*2026/)).toBeVisible();
  await expect(tarjeta.getByText('Estado del debate: En progreso')).toBeVisible();
  await expect(seccion).not.toContainText(/A favor|En contra|A_FAVOR|EN_CONTRA/);
  await seccion.getByLabel('Filtrar por tipo').selectOption('PROPUESTA');
  await expect(seccion.getByText('No hay participaciones de este tipo.')).toBeVisible();
  await seccion.getByLabel('Filtrar por tipo').selectOption('DEBATE');
  await tarjeta.getByRole('button', { name: 'Ver debate' }).click();
  await expect(page.getByRole('dialog').getByRole('heading', { name: 'Movilidad urbana' })).toBeVisible();
  expect(cuerposVoto).toHaveLength(1);
});

/** Comprueba que «Mis votaciones» lista la participación sin revelar la opción elegida. */
async function verificarMisVotaciones(page: Page) {
  await page.getByRole('button', { name: 'Mis votaciones' }).click();
  const seccion = page.locator('section[aria-labelledby="titulo-mis-votaciones"]');
  await expect(page.getByRole('heading', { name: 'Mis votaciones', level: 1 })).toBeVisible();
  const tarjeta = seccion.getByRole('article').filter({ hasText: 'Plaza principal' });
  await expect(tarjeta.getByRole('heading', { name: 'Plaza principal' })).toBeVisible();
  await expect(tarjeta.getByText('Medio ambiente')).toBeVisible();
  await expect(tarjeta.getByText(/Participación registrada · .*2026/)).toBeVisible();
  await expect(tarjeta.getByText('Estado de la propuesta: En progreso')).toBeVisible();
  await expect(seccion).not.toContainText(/A favor|En contra|A_FAVOR|EN_CONTRA/);
}

test('un 403 de votación explica que se requiere cuenta verificada y mantiene la sesión', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [{
      idPropuesta: 33,
      titulo: 'Parque del barrio',
      descripcion: 'Espacio verde comunitario',
      estado: 'EN_PROGRESO',
      imagenes: [],
    }],
  }));
  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/comentarios/contenido**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/votos/propuesta', (ruta) => ruta.fulfill({ status: 403 }));
  await page.route('**/ciudadanos/mia', (ruta) => ruta.fulfill({
    json: { estadoVerificacion: 'VERIFICADO', fechaRegistro: '2026-10-20T10:00:00Z' },
  }));
  await page.route('**/participaciones/mias', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/propuestas/33/historial', (ruta) => ruta.fulfill({ json: [] }));

  const participacion = new ParticipacionPage(page);
  await participacion.iniciarSesion(true);
  const dialogo = await participacion.abrirContenido('Parque del barrio');
  await dialogo.getByRole('button', { name: 'A favor' }).click();

  await expect(dialogo.getByRole('alert').filter({ hasText: 'Solo las cuentas ciudadanas verificadas' })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).not.toBeNull();
});
