import { test, expect, type Page } from '@playwright/test';
import { crearTokenPrueba } from '../pages/autenticacion.page';

async function prepararPortalCiudadano(page: Page, ultimaActividad?: number) {
  const token = crearTokenPrueba('CIUDADANO', 'inactividad@example.test');
  await page.route('http://localhost:8080/**', (ruta) => ruta.fulfill({
    status: 503,
    contentType: 'text/plain',
    body: 'API de prueba sin mock',
  }));
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({ json: [] }));
  await page.addInitScript(({ sesion, actividad }) => {
    localStorage.setItem('almavota_token', sesion);
    if (actividad !== undefined) localStorage.setItem('almavota_ultima_actividad_humana', String(actividad));
  }, { sesion: token, actividad: ultimaActividad });
}

test('advierte al minuto 14 y cierra la sesión al minuto 15', async ({ page }) => {
  await page.clock.install();
  await prepararPortalCiudadano(page);
  await page.goto('http://127.0.0.1:5174');

  await page.clock.fastForward(14 * 60 * 1000);
  await expect(page.getByRole('alertdialog')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Continuar sesión' })).toBeFocused();

  await page.clock.fastForward(60 * 1000);
  await expect(page.getByRole('alert')).toContainText('Tu sesión finalizó por inactividad.');
  await expect(page.getByRole('heading', { name: 'Ingresar a AlmaVota' })).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBeNull();
});

test('la acción explícita de continuar reinicia el límite local', async ({ page }) => {
  await page.clock.install();
  await prepararPortalCiudadano(page);
  await page.goto('http://127.0.0.1:5174');

  await page.clock.fastForward(14 * 60 * 1000);
  const continuar = page.getByRole('button', { name: 'Continuar sesión' });
  await expect(continuar).toBeVisible();
  await continuar.click();
  await expect(page.getByRole('alertdialog')).toHaveCount(0);

  await page.clock.fastForward(13 * 60 * 1000 + 59 * 1000);
  await expect(page.getByRole('alertdialog')).toHaveCount(0);
  await page.clock.fastForward(1000);
  await expect(page.getByRole('alertdialog')).toBeVisible();
  await page.clock.fastForward(59 * 1000);
  await expect(page.getByRole('alertdialog')).toBeVisible();
  await page.clock.fastForward(1000);
  await expect(page.getByRole('alert')).toContainText('Tu sesión finalizó por inactividad.');
});

test('la actividad de otra pestaña del mismo origen mantiene sincronizado el aviso', async ({ page, context }) => {
  const ultimaActividad = Date.now() - 14 * 60 * 1000 - 5000;
  await prepararPortalCiudadano(page, ultimaActividad);
  await page.goto('http://127.0.0.1:5174');
  await expect(page.getByRole('alertdialog')).toBeVisible();

  const otraPestana = await context.newPage();
  await prepararPortalCiudadano(otraPestana);
  await otraPestana.goto('http://127.0.0.1:5174');
  await expect(otraPestana.getByRole('alertdialog')).toBeVisible();
  await otraPestana.getByRole('button', { name: 'Continuar sesión' }).click();

  await expect(page.getByRole('alertdialog')).toHaveCount(0);
  expect(await page.evaluate(() => Number(localStorage.getItem('almavota_ultima_actividad_humana'))))
    .toBeGreaterThan(ultimaActividad);
  await otraPestana.close();
});
