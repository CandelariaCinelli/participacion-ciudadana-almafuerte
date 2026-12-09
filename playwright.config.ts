import { defineConfig, devices } from '@playwright/test';

/** Configura Playwright sobre los tres frontends; la suite de interfaz simula la API. */
export default defineConfig({
  testDir: './e2e/tests',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: 'html',
  use: {
    baseURL: process.env.PLAYWRIGHT_BASE_URL ?? 'http://127.0.0.1:5174',
    acceptDownloads: true,
    trace: 'on-first-retry',
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
  webServer: [
    {
      command: 'npm run dev -- --host 0.0.0.0 --port 5173 --strictPort',
      cwd: 'Frontend/FrontAdmin',
      url: 'http://127.0.0.1:5173',
      reuseExistingServer: false,
      env: { VITE_API_URL: 'http://localhost:8080' },
    },
    {
      command: 'npm run dev -- --host 0.0.0.0 --port 5174 --strictPort',
      cwd: 'Frontend/FrontCiud',
      url: 'http://127.0.0.1:5174',
      reuseExistingServer: false,
      env: { VITE_API_URL: 'http://localhost:8080' },
    },
    {
      command: 'npm run dev -- --host 0.0.0.0 --port 5175 --strictPort',
      cwd: 'Frontend/FrontAuditor',
      url: 'http://127.0.0.1:5175',
      reuseExistingServer: false,
      env: { VITE_API_URL: 'http://localhost:8080' },
    },
  ],
});
