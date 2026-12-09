import { expect, test } from '@playwright/test';
import {
  API,
  cabecera,
  ciudadanoVerificado,
  contarEnBaseDeDatos,
  crearPropuesta,
  cambiarEstado,
  loginAdmin,
  loginAuditor,
  registrarCiudadano,
  unico,
  votar,
} from '../support/api';

test.describe('Propuestas y votación (backend real + PostgreSQL)', () => {
  test('una propuesta creada por un ciudadano queda pendiente hasta que el administrador la aprueba', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const ciudadano = await ciudadanoVerificado(request, tokenAdmin);
    const titulo = unico('Propuesta aprobable');
    const id = await crearPropuesta(request, ciudadano.token, titulo);

    const estadoInicial = contarEnBaseDeDatos(`SELECT count(*) FROM tbl_propuesta WHERE id_propuesta = ${id} AND estado = 'PENDIENTE'`);
    expect(estadoInicial).toBe(1);

    expect(await cambiarEstado(request, tokenAdmin, id, 'EN_PROGRESO')).toBe(200);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM tbl_propuesta WHERE id_propuesta = ${id} AND estado = 'EN_PROGRESO'`)).toBe(1);
  });

  test('voto válido se registra una vez; el duplicado responde 409 y no altera los conteos', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const tokenAuditor = await loginAuditor(request);
    const votante = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, votante.token, unico('Votación válida'));
    await cambiarEstado(request, tokenAdmin, id, 'EN_PROGRESO');

    const primero = await votar(request, votante.token, id, 'A_FAVOR');
    expect(primero.status()).toBe(200);
    expect(await primero.json()).toEqual({ mensaje: 'Tu participación fue registrada.' });
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM participacion WHERE id_propuesta = ${id}`)).toBe(1);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM voto_propuesta WHERE id_propuesta = ${id}`)).toBe(1);

    const duplicado = await votar(request, votante.token, id, 'EN_CONTRA');
    expect(duplicado.status()).toBe(409);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM voto_propuesta WHERE id_propuesta = ${id}`)).toBe(1);

    const resultado = await request.get(`${API}/resultados/auditor/propuestas/${id}`, { headers: cabecera(tokenAuditor) });
    expect(resultado.status()).toBe(200);
    expect(((await resultado.json()) as { totalVotos: number }).totalVotos).toBe(1);
  });

  test('ciudadano no verificado no puede votar y no deja rastro en la base de datos', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const creador = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, creador.token, unico('Votación restringida'));
    await cambiarEstado(request, tokenAdmin, id, 'EN_PROGRESO');
    const pendiente = await registrarCiudadano(request);

    const respuesta = await votar(request, pendiente.token, id, 'A_FAVOR');
    expect(respuesta.status()).toBe(403);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM participacion WHERE id_propuesta = ${id}`)).toBe(0);
  });

  test('votación cerrada responde 423 y no registra voto', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const votante = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, votante.token, unico('Votación cerrada'));
    await cambiarEstado(request, tokenAdmin, id, 'EN_PROGRESO');
    expect(await cambiarEstado(request, tokenAdmin, id, 'TERMINADO')).toBe(200);

    const respuesta = await votar(request, votante.token, id, 'A_FAVOR');
    expect(respuesta.status()).toBe(423);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM voto_propuesta WHERE id_propuesta = ${id}`)).toBe(0);
  });

  test('opción de voto inválida responde 400 y no registra participación', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const votante = await ciudadanoVerificado(request, tokenAdmin);
    const id = await crearPropuesta(request, votante.token, unico('Opción inválida'));
    await cambiarEstado(request, tokenAdmin, id, 'EN_PROGRESO');

    const respuesta = await votar(request, votante.token, id, null);
    expect(respuesta.status()).toBe(400);
    expect(contarEnBaseDeDatos(`SELECT count(*) FROM participacion WHERE id_propuesta = ${id}`)).toBe(0);
  });

  test('la consistencia de la auditoría confirma que participaciones y votos coinciden', async ({ request }) => {
    const tokenAdmin = await loginAdmin(request);
    const tokenAuditor = await loginAuditor(request);
    const id = await crearPropuesta(request, (await ciudadanoVerificado(request, tokenAdmin)).token, unico('Consistencia'));
    await cambiarEstado(request, tokenAdmin, id, 'EN_PROGRESO');
    for (const opcion of ['A_FAVOR', 'EN_CONTRA'] as const) {
      const votante = await ciudadanoVerificado(request, tokenAdmin);
      expect((await votar(request, votante.token, id, opcion)).status()).toBe(200);
    }

    const consistencia = await request.get(`${API}/resultados/auditor/propuestas/${id}/consistencia`, { headers: cabecera(tokenAuditor) });
    expect(consistencia.status()).toBe(200);
    const datos = (await consistencia.json()) as { participaciones: number; votosAnonimos: number; consistente: boolean };
    expect(datos).toMatchObject({ participaciones: 2, votosAnonimos: 2, consistente: true });
  });
});
