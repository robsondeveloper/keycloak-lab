// Critérios de aceite específicos do keycloak-lab (labs-spec/01-keycloak-lab.md, seção 10), um por teste.
// Cada teste roda num contexto novo do navegador (sem cookies), então faz o próprio login quando precisa.
import { claim, entrarNoKeycloak, expect, fluxoCodigo, semViolacoes, test } from './apoio';

test('fluxo de código + PKCE pela tela de login real, com a linha do tempo no terminal', async ({ page }) => {
  await fluxoCodigo(page, { usuario: 'ana' });

  await expect(page.locator('.linha-tempo > li')).toHaveCount(3); // authorize → callback → troca do code
  const terminal = page.locator('app-terminal-dock');
  await expect(terminal).toContainText('openid-connect/token');
  await expect(terminal).toContainText(/code_verifier=\S{4}••••/);
  expect(await claim(page, 'preferred_username')).toBe('ana');
  await semViolacoes(page);
});

test('anatomia valida a assinatura pela JWKS mostrando o kid e reprova o payload adulterado', async ({ page }) => {
  await fluxoCodigo(page, { usuario: 'ana' });
  await page.getByRole('link', { name: /Anatomia dos tokens/ }).click();

  await page.getByRole('button', { name: 'Access token' }).click();
  await page.getByRole('button', { name: 'Decodificar e validar' }).click();
  await expect(page.getByText('assinatura válida').first()).toBeVisible();
  await expect(page.locator('main')).toContainText(/conferida com a chave \S+/);
  await semViolacoes(page);

  await page.getByRole('button', { name: 'Adulterar o payload' }).click();
  await page.getByRole('button', { name: 'Decodificar e validar' }).click();
  await expect(page.getByText(/NÃO confere/).first()).toBeVisible();
  await semViolacoes(page);
});

test('API protegida devolve 401, 403 e 200 conforme o token e o papel', async ({ page }) => {
  await fluxoCodigo(page, { usuario: 'ana' }); // o "token do último login" da matriz
  await page.getByRole('link', { name: /Serviço a serviço/ }).click();
  await page.getByRole('button', { name: 'Obter token (client credentials)' }).click();
  await expect(page.getByRole('button', { name: 'Obter outro token' })).toBeVisible();

  const chamar = async (operacao: string, origem: string): Promise<string> => {
    await page.getByRole('button', { name: `Chamar ${operacao} com ${origem}` }).click();
    const celula = page.getByRole('button', { name: new RegExp(`^${operacao} com ${origem}: \\d+`) });
    await expect(celula).toBeVisible();
    return (await celula.getAttribute('aria-label'))?.match(/: (\d+)/)?.[1] ?? '';
  };
  expect(await chamar('GET pedidos', 'Sem token')).toBe('401');
  expect(await chamar('GET pedidos', 'Token do serviço')).toBe('200');
  expect(await chamar('POST pedidos', 'Token do serviço')).toBe('403');
  expect(await chamar('GET relatorios', 'Token do último login')).toBe('200'); // ana é gerente

  const terminal = page.locator('app-terminal-dock');
  await expect(terminal).toContainText('api>');
  await expect(terminal).toContainText('/v1/protegido/pedidos');
  await semViolacoes(page);
});

test('device flow concluído em outra aba, com authorization_pending e slow_down', async ({ page, browser }) => {
  await page.goto('/dispositivo');
  await page.getByRole('button', { name: 'Ligar a TV (iniciar)' }).click();
  const codigo = (await page.locator('.tela__codigo').innerText()).trim();

  await page.getByRole('button', { name: 'Consultar agora' }).click();
  await expect(page.locator('[data-situacao="PENDENTE"]').first()).toBeVisible();
  await page.getByRole('button', { name: 'Consultar duas vezes seguidas' }).click();
  await expect(page.locator('[data-situacao="DEVAGAR"]').first()).toBeVisible();

  // Outra aba, outra pessoa: bruno abre a URL de verificação e aprova
  const verificacao = await page.getByRole('link', { name: 'Abrir a verificação em nova aba' }).getAttribute('href');
  const contextoBruno = await browser.newContext({ locale: 'pt-BR' });
  const aba = await contextoBruno.newPage();
  await aba.goto(verificacao!);
  if (await aba.locator('#device-user-code').count()) {
    await aba.fill('#device-user-code', codigo);
    await aba.locator('input[type=submit], button[type=submit]').first().click();
  }
  await entrarNoKeycloak(aba, 'bruno');
  const aceitar = aba.locator('input[name=accept], button[name=accept]');
  if (await aceitar.count()) await aceitar.first().click();
  await aba.waitForLoadState('load');
  await contextoBruno.close();

  // Depois do slow_down o intervalo é de 10 s: consultar antes disso daria slow_down de novo
  await page.waitForTimeout(11_000);
  await page.getByRole('button', { name: 'Consultar agora' }).click();
  await expect(page.locator('[data-situacao="CONCLUIDO"]').first()).toBeVisible();
  await expect(page.locator('main')).toContainText('bruno');
  await semViolacoes(page);
});

test('diego (LDAP) faz login pelo Keycloak depois da sincronização', async ({ page }) => {
  await page.goto('/federacao');
  await page.getByRole('button', { name: 'Sincronizar tudo' }).click();
  await expect(page.getByText(/imported users|updated users/).first()).toBeVisible();
  await semViolacoes(page);

  await fluxoCodigo(page, { usuario: 'diego' });
  expect(await claim(page, 'preferred_username')).toBe('diego');
});

test('e-mail de ação chega ao Mailpit e o link em localhost:28400 abre a troca de senha', async ({ page, context }) => {
  await page.goto('/autenticacao');
  const envio = page.locator('section', { has: page.getByRole('button', { name: 'Enviar e-mail' }) });
  await envio.getByLabel('Usuário').fill('carla');
  await envio.getByRole('checkbox', { name: /UPDATE_PASSWORD/ }).check();
  await envio.getByRole('button', { name: 'Enviar e-mail' }).click();

  const link = page.getByRole('link', { name: 'Abrir o link do e-mail' });
  await expect(link).toBeVisible();
  const href = (await link.getAttribute('href')) ?? '';
  expect(href).toMatch(/^http:\/\/localhost:28400\/realms\/lab\/login-actions\/action-token\?key=/);
  await semViolacoes(page);

  const email = await context.newPage();
  await email.goto(href);
  await email.locator('a[href*="action-token"]').first().click(); // "Clique aqui para continuar"
  await expect(email.locator('#password-new')).toBeVisible();
});

test('backchannel logout recebido pelo backend e exibido ao vivo', async ({ page }) => {
  await fluxoCodigo(page, { usuario: 'ana', client: 'lab-bff' });
  const sid = await claim(page, 'sid');
  expect(sid).toBeTruthy();

  await page.getByRole('link', { name: /Sessões e eventos/ }).click();
  await expect(page.getByText('ao vivo (SSE)')).toBeVisible();
  const sessao = page.locator('tbody tr', { hasText: sid! });
  await sessao.getByRole('button', { name: 'Derrubar a sessão de ana' }).click();

  // O Keycloak chama o backend pelo canal de trás; o backend valida e publica no SSE
  const recebido = page.locator('li.recebido', { hasText: sid! });
  await expect(recebido).toBeVisible();
  await expect(recebido.locator('.badge--ok')).toHaveText('válido');
  await semViolacoes(page);
});

test('step-up por ACR: lab-bff com acr=senha devolve a claim acr', async ({ page }) => {
  await fluxoCodigo(page, { usuario: 'bruno', client: 'lab-bff', consulta: '?client=lab-bff&acr=senha' });
  expect(await claim(page, 'acr')).toBe('senha');
});
