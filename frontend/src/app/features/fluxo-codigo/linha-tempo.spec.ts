import { explicarEtapa } from './linha-tempo';

describe('explicarEtapa', () => {
  it('explica authorize, callback, troca do code e repetição', () => {
    expect(
      explicarEtapa(
        {
          alvo: 'NAVEGADOR',
          caminho: '/realms/lab/protocol/openid-connect/auth?client_id=lab-spa',
        },
        0,
      ),
    ).toContain('tela de login');
    expect(
      explicarEtapa({ alvo: 'NAVEGADOR', caminho: '/v1/fluxos/callback?code=abcd••••' }, 1),
    ).toContain('callback');
    expect(
      explicarEtapa({ alvo: 'KEYCLOAK', caminho: '/realms/lab/protocol/openid-connect/token' }, 2),
    ).toContain('code_verifier');
    expect(
      explicarEtapa({ alvo: 'KEYCLOAK', caminho: '/realms/lab/protocol/openid-connect/token' }, 3),
    ).toContain('uso único');
    expect(explicarEtapa({ alvo: 'LDAP', caminho: 'ou=people' }, 0)).toBe('');
  });
});
