import AxeBuilder from '@axe-core/playwright';
import { expect, test as base, type Page } from '@playwright/test';

/** Senhas de estudo dos usuários que o preparar cria (as mesmas do README). */
export const SENHAS = {
  ana: 'senha-ana-123',
  bruno: 'senha-bruno-123',
  diego: 'senha-diego-123',
} as const;
export type Usuario = keyof typeof SENHAS;

/** Todo teste falha se a página registrar erro no console do navegador. */
export const test = base.extend<{ errosConsole: string[] }>({
  errosConsole: [
    async ({ page }, use) => {
      const erros: string[] = [];
      page.on('pageerror', (e) => erros.push(e.message));
      page.on('console', (m) => {
        if (m.type() === 'error') erros.push(m.text());
      });
      await use(erros);
      expect(erros, 'erros no console do navegador').toEqual([]);
    },
    { auto: true },
  ],
});
export { expect };

/** Preenche a tela de login do Keycloak. Com sessão SSO e prompt=login, ele pede só a senha. */
export async function entrarNoKeycloak(page: Page, usuario: Usuario): Promise<void> {
  await expect(page.locator('#password')).toBeVisible();
  if (await page.locator('#username').count()) await page.fill('#username', usuario);
  await page.fill('#password', SENHAS[usuario]);
  await page.click('#kc-login');
}

/** Authorization Code + PKCE pela tela do lab: gera a URL, faz login no Keycloak e espera o resultado. */
export async function fluxoCodigo(
  page: Page,
  { usuario, client = 'lab-spa', consulta = '' }: { usuario: Usuario; client?: 'lab-spa' | 'lab-bff'; consulta?: string },
): Promise<void> {
  await page.goto(`/fluxo-codigo${consulta}`);
  await page.getByRole('radio', { name: client }).check();
  await page.getByRole('button', { name: 'Gerar URL de autorização' }).click();
  await page.getByRole('link', { name: 'Abrir a tela de login do Keycloak' }).click();
  await entrarNoKeycloak(page, usuario);
  await page.waitForURL(/\/fluxo-codigo\?state=/);
  await expect(page.locator('.badge--ok').first()).toBeVisible();
}

/** Valor de uma claim nas tabelas de claims da página (access ou ID token). */
export async function claim(page: Page, nome: string): Promise<string | null> {
  return page.evaluate((procurada) => {
    for (const linha of document.querySelectorAll('app-tabela-claims tbody tr')) {
      const celulas = linha.querySelectorAll('th, td');
      if (celulas[0]?.textContent?.trim() === procurada) return celulas[1]?.textContent?.trim() ?? null;
    }
    return null;
  }, nome);
}

/** axe-core no navegador de verdade (com contraste de cores): WCAG 2.0, 2.1 e 2.2 A/AA e boas práticas. */
export async function semViolacoes(page: Page): Promise<void> {
  const resultado = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa', 'best-practice'])
    .analyze();
  const violacoes = resultado.violations.map(
    (v) => `${v.id} (${v.impact}) x${v.nodes.length}: ${v.nodes.slice(0, 3).map((n) => n.target.join(' ')).join(' | ')}`,
  );
  expect(violacoes, `violações do axe em ${page.url()}`).toEqual([]);
}
