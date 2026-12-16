const { defineConfig, devices } = require('@playwright/test');
const ambiente = require('./helpers/ambiente');

module.exports = defineConfig({
  testDir: './tests',
  outputDir: './test-results',
  globalSetup: require.resolve('./helpers/global-setup'),
  globalTeardown: require.resolve('./helpers/global-teardown'),
  fullyParallel: false,
  workers: 1,
  retries: 0,
  timeout: 60000,
  expect: { timeout: 10000 },
  reporter: [
    ['list'],
    ['html', { outputFolder: 'relatorio/html', open: 'never' }],
  ],
  use: {
    ...devices['Desktop Chrome'],
    baseURL: ambiente.baseUrl,
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    locale: 'pt-BR',
    timezoneId: 'America/Sao_Paulo',
  },
});
