// Cada tela no estado inicial passa no axe-core no navegador de verdade, com contraste de cores
// (o teste do frontend roda no jsdom, que não calcula cores). Os estados com dados são conferidos
// nos testes de criterios.spec.ts.
import { expect, semViolacoes, test } from './apoio';

const ROTAS = ['/', '/clients', '/fluxo-codigo', '/tokens', '/servicos', '/dispositivo', '/usuarios', '/federacao', '/autenticacao', '/eventos', '/console'];

for (const rota of ROTAS) {
  test(`${rota} passa no axe (WCAG 2.x A/AA, com contraste)`, async ({ page }) => {
    await page.goto(rota);
    await expect(page.locator('main h1')).toBeVisible();
    // Espera as listas carregarem. /eventos mantém o SSE aberto, então a rede nunca fica ociosa por lá.
    await page.waitForLoadState('networkidle', { timeout: 5_000 }).catch(() => undefined);
    await semViolacoes(page);
  });
}
