import { expect, type Page } from '@playwright/test';

export type RolPrueba = 'CIUDADANO' | 'ADMINISTRADOR' | 'AUDITOR';

/** Genera un JWT sintético para verificar en aislamiento las rutas dependientes del rol. */
export function crearTokenPrueba(
  rol: RolPrueba,
  email = 'qa@example.test',
  exp = Math.floor(Date.now() / 1000) + 3600,
): string {
  const payload = Buffer.from(JSON.stringify({
    sub: email,
    rol,
    exp,
  })).toString('base64url');
  return `cabecera.${payload}.firma-de-prueba`;
}

/** Centraliza el ingreso en los tres sitios usando una respuesta de autenticación controlada. */
export class AutenticacionPage {
  constructor(private readonly pagina: Page) {}

  async prepararServicios(rol: RolPrueba, email = 'qa@example.test') {
    const token = crearTokenPrueba(rol, email);
    await this.pagina.route('http://localhost:8080/**', (ruta) => ruta.fulfill({
      status: 503,
      contentType: 'text/plain',
      body: 'API de prueba sin mock',
    }));
    await this.pagina.route('**/auth/login', (ruta) => ruta.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({ token }),
    }));
    await this.pagina.route('**/propuestas/traer**', (ruta) => ruta.fulfill({ json: [] }));
    await this.pagina.route('**/debates/traer**', (ruta) => ruta.fulfill({ json: [] }));
    await this.pagina.route('**/resultados/propuestas/**', (ruta) => ruta.fulfill({
      json: {
        idContenido: 1,
        tipoContenido: 'PROPUESTA',
        titulo: 'Propuesta de prueba',
        totalVotos: 0,
        resultados: [
          { voto: 'A_FAVOR', cantidadVotos: 0, porcentaje: 0 },
          { voto: 'EN_CONTRA', cantidadVotos: 0, porcentaje: 0 },
        ],
      },
    }));
    await this.pagina.route('**/resultados/debates/**', (ruta) => ruta.fulfill({
      json: {
        idContenido: 1,
        tipoContenido: 'DEBATE',
        titulo: 'Debate de prueba',
        totalVotos: 0,
        resultados: [
          { voto: 'A_FAVOR', cantidadVotos: 0, porcentaje: 0 },
          { voto: 'EN_CONTRA', cantidadVotos: 0, porcentaje: 0 },
        ],
      },
    }));
    await this.pagina.route('**/ciudadanos/traer**', (ruta) => ruta.fulfill({ json: [] }));
    await this.pagina.route('**/ciudadanos/mia', (ruta) => ruta.fulfill({
      json: { estadoVerificacion: 'VERIFICADO', fechaRegistro: '2026-10-20T10:00:00Z', fechaResolucion: '2026-10-21T10:00:00Z' },
    }));
    await this.pagina.route('**/resultados/auditor/verificaciones', (ruta) => ruta.fulfill({
      json: { pendientes: 0, verificados: 0, rechazados: 0 },
    }));
    await this.pagina.route('**/administradores/traer**', (ruta) => ruta.fulfill({ json: [] }));
    await this.pagina.route('**/auditores/traer**', (ruta) => ruta.fulfill({ json: [] }));
    return token;
  }

  async ingresarEnFrontAdmin(rol: RolPrueba, email = 'qa@example.test') {
    await this.prepararServicios(rol, email);
    await this.pagina.goto('http://127.0.0.1:5173/login');
    await this.pagina.getByPlaceholder('Correo electrónico').fill(email);
    await this.pagina.getByPlaceholder('Contraseña').fill('clave-de-prueba');
    await this.pagina.getByRole('button', { name: 'Ingresar' }).click();
  }

  async ingresarComoCiudadano(email = 'ciudadano@example.test', serviciosPreparados = false) {
    if (!serviciosPreparados) await this.prepararServicios('CIUDADANO', email);
    await this.pagina.goto('http://127.0.0.1:5174');
    await this.pagina.getByRole('button', { name: 'Ingresar' }).click();
    await this.pagina.locator('input[name="email"]').fill(email);
    await this.pagina.locator('input[name="password"]').fill('clave-de-prueba');
    await this.pagina.getByRole('button', { name: 'Iniciar Sesión' }).click();
    await expect(this.pagina.getByRole('heading', { name: 'Propuestas y debates' })).toBeVisible();
  }

  async ingresarComoAuditor(email = 'auditor@example.test') {
    await this.prepararServicios('AUDITOR', email);
    await this.pagina.goto('http://127.0.0.1:5175');
    await this.pagina.locator('input[name="email"]').fill(email);
    await this.pagina.locator('input[name="password"]').fill('clave-de-prueba');
    await this.pagina.getByRole('button', { name: 'Iniciar Sesión' }).click();
    await expect(this.pagina.getByRole('heading', { name: 'Resultados y trazabilidad' })).toBeVisible();
  }
}
