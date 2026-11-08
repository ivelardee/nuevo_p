const { defineConfig, devices } = require('@playwright/test');
module.exports = defineConfig({
  testDir: './src/test/e2e', timeout: 60000, workers: 1, fullyParallel: false,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: { baseURL: 'http://127.0.0.1:18080', trace: 'retain-on-failure', screenshot: 'only-on-failure' },
  projects: [
    { name: 'escritorio', use: { ...devices['Desktop Chrome'] } },
    { name: 'movil', use: { ...devices['Pixel 7'] } }
  ],
  webServer: { command: `${process.platform === 'win32' ? 'powershell.exe' : 'pwsh'} -NoProfile -ExecutionPolicy Bypass -File operacion/Start-E2E.ps1`,
    url: 'http://127.0.0.1:18080/login', reuseExistingServer: false, timeout: 180000 }
});
