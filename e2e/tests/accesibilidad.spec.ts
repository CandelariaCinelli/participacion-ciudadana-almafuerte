import AxeBuilder from '@axe-core/playwright';
import { test, expect } from '@playwright/test';
import { AutenticacionPage, crearTokenPrueba } from '../pages/autenticacion.page';

const etiquetasWCAG = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

function luminancia(color: string) {
  const canales = color.match(/\d+(?:\.\d+)?/g)?.slice(0, 3).map(Number);
  if (!canales || canales.length !== 3) throw new Error(`Color no reconocido: ${color}`);
  const lineales = canales.map((canal) => {
    const normalizado = canal / 255;
    return normalizado <= 0.04045 ? normalizado / 12.92 : ((normalizado + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * lineales[0] + 0.7152 * lineales[1] + 0.0722 * lineales[2];
}

function contraste(colorUno: string, colorDos: string) {
  const [claro, oscuro] = [luminancia(colorUno), luminancia(colorDos)].sort((a, b) => b - a);
  return (claro + 0.05) / (oscuro + 0.05);
}

test('landing ciudadana cumple el análisis automático WCAG 2.2 AA', async ({ page }) => {
  await page.route('http://localhost:8080/**', (ruta) => ruta.fulfill({ status: 503, body: 'API de prueba sin mock' }));
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/debates/traer**', (ruta) => ruta.fulfill({ json: [] }));
  await page.goto('http://127.0.0.1:5174');
  const resultado = await new AxeBuilder({ page }).withTags(etiquetasWCAG).analyze();
  expect(resultado.violations).toEqual([]);
});

test('formulario de acceso ciudadano expone controles etiquetados y se adapta a cuatro anchos', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.goto('http://127.0.0.1:5174');
  await page.getByRole('button', { name: 'Ingresar' }).click();

  const resultado = await new AxeBuilder({ page }).withTags(etiquetasWCAG).analyze();
  expect(resultado.violations).toEqual([]);
  await expect(page.getByLabel('Correo Electrónico:')).toBeVisible();
  await expect(page.getByLabel('Contraseña:')).toBeVisible();

  for (const width of [375, 767, 768, 1024]) {
    await page.setViewportSize({ width, height: 900 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
  }
});

test('formulario de acceso ciudadano anuncia errores y mantiene foco visible', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.route('**/auth/login', (ruta) => ruta.fulfill({ status: 401, body: '{}' }));
  await page.goto('http://127.0.0.1:5174');
  await page.getByRole('button', { name: 'Ingresar' }).click();

  const correo = page.getByLabel('Correo Electrónico:');
  await correo.focus();
  const estilosCorreo = await correo.evaluate((element) => {
    const estilos = getComputedStyle(element);
    return {
      borde: estilos.borderTopColor,
      fondo: estilos.backgroundColor,
      foco: estilos.outlineColor,
      anchoFoco: estilos.outlineWidth,
    };
  });
  expect(estilosCorreo.anchoFoco).toBe('3px');
  expect(contraste(estilosCorreo.borde, estilosCorreo.fondo)).toBeGreaterThanOrEqual(3);
  expect(contraste(estilosCorreo.foco, estilosCorreo.fondo)).toBeGreaterThanOrEqual(3);
  const botonIngreso = page.getByRole('button', { name: 'Iniciar Sesión' });
  const contrasteBotonIngreso = await botonIngreso.evaluate((element) => {
    const estilos = getComputedStyle(element);
    return { texto: estilos.color, fondo: estilos.backgroundColor };
  });
  expect(contraste(contrasteBotonIngreso.texto, contrasteBotonIngreso.fondo)).toBeGreaterThanOrEqual(4.5);
  await page.keyboard.press('Tab');
  await expect(page.getByLabel('Contraseña:')).toBeFocused();
  await page.keyboard.press('Tab');
  await expect(botonIngreso).toBeFocused();
  await correo.fill('qa@example.test');
  await page.getByLabel('Contraseña:').fill('clave-de-prueba');
  await page.getByRole('button', { name: 'Iniciar Sesión' }).click();
  await expect(page.getByRole('alert')).toContainText('El correo electrónico o la contraseña son incorrectos.');
});

test('formulario de votación tiene controles accesibles y no desborda en cuatro anchos', async ({ page }) => {
  const autenticacion = new AutenticacionPage(page);
  await autenticacion.prepararServicios('CIUDADANO');
  await page.route('**/propuestas/traer**', (ruta) => ruta.fulfill({
    json: [{
      idPropuesta: 66,
      titulo: 'Plaza accesible',
      descripcion: 'Mejoras para la plaza',
      estado: 'EN_PROGRESO',
      imagenes: [],
    }],
  }));
  await page.route('**/participaciones/mias', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/comentarios/contenido**', (ruta) => ruta.fulfill({ json: [] }));
  await page.route('**/votos/propuesta', (ruta) => ruta.fulfill({
    status: 200,
    json: { mensaje: 'Tu participación fue registrada.' },
  }));

  await autenticacion.ingresarComoCiudadano('qa@example.test', true);
  const detalle = page.getByRole('button', { name: /Plaza accesible/ });
  await detalle.click();
  const dialogo = page.getByRole('dialog');
  const resultado = await new AxeBuilder({ page }).withTags(etiquetasWCAG).analyze();
  expect(resultado.violations).toEqual([]);
  await expect(dialogo.getByRole('group', { name: 'Votar' })).toBeVisible();
  const aFavor = dialogo.getByRole('button', { name: 'A favor' });
  const enContra = dialogo.getByRole('button', { name: 'En contra' });
  await expect(aFavor).toBeVisible();
  await expect(enContra).toBeVisible();
  for (const boton of [aFavor, enContra]) {
    await boton.hover();
    const colores = await boton.evaluate((element) => {
      const estilos = getComputedStyle(element);
      return { texto: estilos.color, fondo: estilos.backgroundColor };
    });
    expect(contraste(colores.texto, colores.fondo)).toBeGreaterThanOrEqual(4.5);
  }
  await aFavor.focus();
  await page.keyboard.press('Tab');
  await expect(enContra).toBeFocused();
  await page.keyboard.press('Shift+Tab');
  await aFavor.press('Enter');
  await expect(dialogo.getByText(/Tu participación quedó registrada/)).toBeVisible();

  for (const width of [375, 767, 768, 1024]) {
    await page.setViewportSize({ width, height: 900 });
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width);
  }
});

test('una cuenta ciudadana no puede abrir la ruta administrativa', async ({ page }) => {
  const token = crearTokenPrueba('CIUDADANO');
  await page.addInitScript((sesion) => localStorage.setItem('almavota_token', sesion), token);
  await page.goto('http://127.0.0.1:5173/admin');
  await expect(page).toHaveURL(/127\.0\.0\.1:5173\/admin$/);
  await expect(page.getByRole('alert')).toContainText('No tenés permisos');
  expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBe(token);
});

test('formulario de acceso auditor cumple el análisis WCAG 2.2 AA', async ({ page }) => {
  await page.goto('http://127.0.0.1:5175');
  const resultado = await new AxeBuilder({ page }).withTags(etiquetasWCAG).analyze();
  expect(resultado.violations).toEqual([]);
});