import { defineConfig, devices } from '@playwright/test';

/**
 * Suite E2E real: requiere el stack de Docker Compose en ejecución (backend + PostgreSQL + portales).
 * No intercepta respuestas: cada prueba habla con el backend real. Ver docs/qa/E2E_REAL.md.
 */
export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  workers: 1,
  retries: 0,
  forbidOnly: !!process.env.CI,
  timeout: 60_000,
  reporter: [['list'], ['html', { open: 'never', outputFolder: '../playwright-report-real' }]],
  use: {
    baseURL: process.env.E2E_CIUDADANO_URL ?? 'http://localhost:5174',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});
