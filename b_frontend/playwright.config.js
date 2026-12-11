import { defineConfig } from '@playwright/test'

/**
 * Configuração dos testes E2E do LeadWay.
 *
 * Os testes conversam com a aplicação real em http://localhost:5173.
 * O backend Spring precisa estar no ar em http://localhost:8080 (o Vite faz
 * proxy de /api para ele). As massas de dados são criadas pela própria API
 * antes de cada cenário, para que a suíte possa rodar repetidamente.
 */
export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  workers: 1,
  timeout: 90_000,
  expect: { timeout: 15_000 },
  reporter: [['list']],
  use: {
    baseURL: 'http://localhost:5173',
    viewport: { width: 1440, height: 900 },
    locale: 'pt-BR',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  webServer: {
    command: 'npm run dev',
    url: 'http://localhost:5173',
    reuseExistingServer: true,
    timeout: 120_000,
  },
})
