import { expect, test } from '@playwright/test';
import { PORTAL } from '../support/api';

test.describe('Accesibilidad de formularios principales (portal ciudadano)', () => {
  test('el registro se localiza por etiqueta y se recorre con teclado en orden', async ({ page }) => {
    await page.goto(PORTAL.ciudadano);
    await page.getByRole('button', { name: 'Crear cuenta', exact: true }).first().click();

    const nombre = page.getByLabel('Nombre Completo:');
    await nombre.focus();
    await expect(nombre).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(page.getByLabel('Email:')).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(page.getByLabel('DNI / Documento:')).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(page.getByLabel('Contraseña')).toBeFocused();
  });

  test('una contraseña corta se rechaza en el propio formulario con mensaje visible', async ({ page }) => {
    await page.goto(PORTAL.ciudadano);
    await page.getByRole('button', { name: 'Crear cuenta', exact: true }).first().click();
    await page.getByLabel('Nombre Completo:').fill('Ana Accesible');
    await page.getByLabel('Email:').fill('ana.accesible@example.test');
    await page.getByLabel('DNI / Documento:').fill('30111222');
    await page.getByLabel('Contraseña').fill('corta-1');
    await page.getByLabel('Contraseña').press('Enter');

    await expect(page.getByText(/al menos 12 caracteres/)).toBeVisible();
  });
});
