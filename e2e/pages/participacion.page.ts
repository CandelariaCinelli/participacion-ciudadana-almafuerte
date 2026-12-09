import { expect, type Page } from '@playwright/test';
import { AutenticacionPage } from './autenticacion.page';

/** Encapsula interacciones habituales del área ciudadana para las pruebas E2E. */
export class ParticipacionPage {
  constructor(private readonly pagina: Page) {}

  async iniciarSesion(serviciosPreparados = false) {
    await new AutenticacionPage(this.pagina).ingresarComoCiudadano(
      'ciudadano@example.test',
      serviciosPreparados,
    );
  }

  async abrirCrearPropuesta() {
    await this.pagina.getByRole('button', { name: /Crear iniciativa/ }).click();
    await expect(this.pagina.getByRole('heading', { name: 'Compartí una iniciativa' })).toBeVisible();
  }

  async abrirContenido(titulo: string) {
    await this.pagina.locator('.tarjeta-contenido').filter({
      has: this.pagina.getByRole('heading', { name: titulo }),
    }).click();
    return this.pagina.getByRole('dialog');
  }
}
