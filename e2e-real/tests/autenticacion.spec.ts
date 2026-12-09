import { expect, test } from '@playwright/test';
import {
  API,
  CLAVE_CIUDADANO,
  PORTAL,
  ciudadanoVerificado,
  contarEnBaseDeDatos,
  loginAdmin,
  registrarCiudadano,
  unico,
} from '../support/api';

test.describe('Registro y autenticación (backend real)', () => {
  test('registro válido devuelve token y persiste la cuenta pendiente', async ({ request }) => {
    const ciudadano = await registrarCiudadano(request);
    expect(ciudadano.token.split('.')).toHaveLength(3);

    const persistidas = contarEnBaseDeDatos(
      `SELECT count(*) FROM ciudadano c JOIN usuario u ON u.id_usuario = c.id_usuario ` +
        `WHERE u.email = '${ciudadano.email}' AND c.estado_verificacion = 'PENDIENTE'`,
    );
    expect(persistidas).toBe(1);
  });

  test('registro con correo ya existente responde 409 y no crea otra cuenta', async ({ request }) => {
    const ciudadano = await registrarCiudadano(request);
    const repetido = await request.post(`${API}/auth/registro`, {
      data: { nombre: 'Repetida', dni: unico('R').slice(0, 20), email: ciudadano.email, password: CLAVE_CIUDADANO },
    });
    expect(repetido.status()).toBe(409);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM usuario WHERE email = '${ciudadano.email}'`)).toBe(1);
  });

  test('contraseña que no cumple la política responde 400 sin crear cuenta', async ({ request }) => {
    const email = `${unico('corta')}@example.test`;
    const respuesta = await request.post(`${API}/auth/registro`, {
      data: { nombre: 'Corta', dni: unico('C').slice(0, 20), email, password: 'corta-1' },
    });
    expect(respuesta.status()).toBe(400);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM usuario WHERE email = '${email}'`)).toBe(0);
  });

  test('credenciales incorrectas responden 401 con el mismo contrato para cuentas inexistentes', async ({ request }) => {
    const ciudadano = await registrarCiudadano(request);
    const clave = await request.post(`${API}/auth/login`, { data: { email: ciudadano.email, password: 'otra-clave-12345' } });
    const inexistente = await request.post(`${API}/auth/login`, { data: { email: unico('no') + '@example.test', password: 'otra-clave-12345' } });
    expect(clave.status()).toBe(401);
    expect(inexistente.status()).toBe(401);
  });

  test('portal ciudadano muestra error genérico al ingresar con credenciales incorrectas', async ({ page, request }) => {
    const ciudadano = await registrarCiudadano(request);
    await page.goto(PORTAL.ciudadano);
    await page.getByRole('button', { name: 'Ingresar', exact: true }).first().click();
    await page.locator('#correo-ciudadano').fill(ciudadano.email);
    await page.locator('#contrasena-ciudadano').fill('otra-clave-12345');
    await page.getByRole('button', { name: 'Iniciar Sesión' }).click();
    await expect(page.getByText('El correo electrónico o la contraseña son incorrectos.')).toBeVisible();
    expect(await page.evaluate(() => localStorage.getItem('almavota_token'))).toBeNull();
  });

  test('portal ciudadano inicia sesión con una cuenta verificada y guarda un token de ciudadano', async ({ page, request }) => {
    const tokenAdmin = await loginAdmin(request);
    const ciudadano = await ciudadanoVerificado(request, tokenAdmin);
    await page.goto(PORTAL.ciudadano);
    await page.getByRole('button', { name: 'Ingresar', exact: true }).first().click();
    await page.locator('#correo-ciudadano').fill(ciudadano.email);
    await page.locator('#contrasena-ciudadano').fill(ciudadano.password);
    await page.getByRole('button', { name: 'Iniciar Sesión' }).click();

    await expect.poll(() => page.evaluate(() => localStorage.getItem('almavota_token'))).not.toBeNull();
    const rol = await page.evaluate(() => {
      const token = localStorage.getItem('almavota_token') ?? '';
      return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))).rol;
    });
    expect(rol).toBe('CIUDADANO');
  });
});
