import { expect, test } from '@playwright/test';
import { API, cabecera, ciudadanoVerificado, loginAdmin, loginAuditor, PORTAL, crearPropuesta, unico } from '../support/api';

test.describe('Autorización por roles (backend real)', () => {
  test('sin token las rutas protegidas responden 401', async ({ request }) => {
    expect((await request.get(`${API}/ciudadanos/traer`)).status()).toBe(401);
    expect((await request.get(`${API}/resultados/auditor/verificaciones`)).status()).toBe(401);
  });

  test('un ciudadano no puede listar ciudadanos ni acceder a resultados de auditoría', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const ciudadano = await ciudadanoVerificado(request, tokenAdmin);
    expect((await request.get(`${API}/ciudadanos/traer`, { headers: cabecera(ciudadano.token) })).status()).toBe(403);
    expect((await request.get(`${API}/resultados/auditor/verificaciones`, { headers: cabecera(ciudadano.token) })).status()).toBe(403);
  });

  test('el auditor puede consultar resultados de auditoría pero no votar ni administrar', async ({ request }) => {
    const tokenAuditor = await loginAuditor(request);
    expect((await request.get(`${API}/resultados/auditor/verificaciones`, { headers: cabecera(tokenAuditor) })).status()).toBe(200);
    const voto = await request.post(`${API}/votos/propuesta`, { headers: cabecera(tokenAuditor), data: { idPropuesta: 1, voto: 'A_FAVOR' } });
    expect(voto.status()).toBe(403);
    expect((await request.get(`${API}/ciudadanos/traer`, { headers: cabecera(tokenAuditor) })).status()).toBe(403);
  });

  test('un administrador no puede votar: la votación es exclusiva de ciudadanos verificados', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const voto = await request.post(`${API}/votos/propuesta`, { headers: cabecera(tokenAdmin), data: { idPropuesta: 1, voto: 'A_FAVOR' } });
    expect(voto.status()).toBe(403);
  });

  test('un ciudadano no puede aprobar propuestas', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const ciudadano = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, ciudadano.token, unico('Propuesta sin permiso'));
    const cambio = await request.put(`${API}/propuestas/estado/${id}?estado=EN_PROGRESO`, { headers: cabecera(ciudadano.token) });
    expect(cambio.status()).toBe(403);
  });

  test('el portal auditor no admite el token de un ciudadano', async ({ page, request }) => {
    const tokenAdmin = await loginAdmin(request);
    const ciudadano = await ciudadanoVerificado(request, tokenAdmin);
    await page.goto(PORTAL.auditor);
    await page.evaluate((token) => localStorage.setItem('almavota_token', token), ciudadano.token);
    await page.reload();
    // El portal auditor no muestra su contenido a un ciudadano y ofrece el enlace a su portal con la sesión.
    const enlace = page.locator('a.boton').first();
    await expect(enlace).toBeVisible();
    await expect(enlace).toHaveAttribute('href', /:5174\/#sesion=/);
    await expect(page.locator('#correo-auditor')).toHaveCount(0);
    // La autorización efectiva la aplica el backend: el token de ciudadano no obtiene resultados de auditoría.
    expect((await request.get(`${API}/resultados/auditor/verificaciones`, { headers: cabecera(ciudadano.token) })).status()).toBe(403);
  });
});
