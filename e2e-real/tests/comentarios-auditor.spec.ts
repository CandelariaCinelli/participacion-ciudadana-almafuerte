import { expect, test } from '@playwright/test';
import {
  API,
  PORTAL,
  CUENTA_AUDITOR,
  cabecera,
  ciudadanoVerificado,
  contarEnBaseDeDatos,
  crearPropuesta,
  cambiarEstado,
  loginAdmin,
  unico,
} from '../support/api';

test.describe('Comentarios y moderación (backend real + PostgreSQL)', () => {
  test('un ciudadano publica un comentario, se persiste con su autor y no expone su correo', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const autor = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, autor.token, unico('Con comentarios'));
    const texto = unico('Comentario E2E');

    const publicacion = await request.post(`${API}/comentarios/contenido`, {
      headers: cabecera(autor.token),
      data: { contenido: texto, tipoContenido: 'PROPUESTA', idContenido: id },
    });
    expect(publicacion.status()).toBe(200);
    expect(contarEnBaseDeDatos(
      `SELECT count(*) FROM tbl_comentario c JOIN usuario u ON u.id_usuario = c.id_ciudadano ` +
        `WHERE c.contenido = '${texto}' AND u.email = '${autor.email}'`,
    )).toBe(1);

    const publico = await request.get(`${API}/comentarios/contenido?tipo=PROPUESTA&id=${id}`);
    const cuerpo = await publico.text();
    expect(cuerpo).toContain(texto);
    expect(cuerpo).not.toContain(autor.email);
  });

  test('un ciudadano no puede editar el comentario de otro ciudadano', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const autor = await ciudadanoVerificado(request, tokenAdmin);
    const intruso = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, autor.token, unico('Edición ajena'));
    await request.post(`${API}/comentarios/contenido`, {
      headers: cabecera(autor.token),
      data: { contenido: 'Original', tipoContenido: 'PROPUESTA', idContenido: id },
    });
    const idComentario = contarEnBaseDeDatos(`SELECT id_comentario FROM tbl_comentario WHERE contenido = 'Original' AND id_contenido = ${id}`);

    const edicion = await request.put(`${API}/comentarios/editar/${idComentario}`, {
      headers: cabecera(intruso.token),
      data: { contenido: 'Modificado por otro' },
    });
    expect(edicion.status()).toBe(403);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM tbl_comentario WHERE id_comentario = ${idComentario} AND contenido = 'Original'`)).toBe(1);
  });

  test('el administrador modera un comentario y desaparece de la lectura pública y de la base de datos', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const autor = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, autor.token, unico('Moderación'));
    const texto = unico('Comentario moderable');
    await request.post(`${API}/comentarios/contenido`, {
      headers: cabecera(autor.token),
      data: { contenido: texto, tipoContenido: 'PROPUESTA', idContenido: id },
    });
    const idComentario = contarEnBaseDeDatos(`SELECT id_comentario FROM tbl_comentario WHERE contenido = '${texto}'`);

    const borrado = await request.delete(`${API}/comentarios/eliminar/${idComentario}`, { headers: cabecera(tokenAdmin) });
    expect(borrado.status()).toBe(200);
    expect(await (await request.get(`${API}/comentarios/contenido?tipo=PROPUESTA&id=${id}`)).text()).not.toContain(texto);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM tbl_comentario WHERE id_comentario = ${idComentario}`)).toBe(0);
  });
});

test.describe('Portal auditor (UI real)', () => {
  test('el auditor inicia sesión en su portal y su token tiene rol AUDITOR', async ({ page }) => {
    await page.goto(PORTAL.auditor);
    await page.locator('#correo-auditor').fill(CUENTA_AUDITOR.email);
    await page.locator('#contrasena-auditor').fill(CUENTA_AUDITOR.password);
    await page.getByRole('button', { name: 'Iniciar Sesión' }).click();

    await expect.poll(() => page.evaluate(() => localStorage.getItem('almavota_token'))).not.toBeNull();
    const rol = await page.evaluate(() => {
      const token = localStorage.getItem('almavota_token') ?? '';
      return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))).rol;
    });
    expect(rol).toBe('AUDITOR');
  });
});
