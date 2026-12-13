import { TestBed } from '@angular/core/testing';
import { TokensLab } from './tokens-lab';

describe('TokensLab', () => {
  beforeEach(() => sessionStorage.clear());

  it('guarda os tokens do último fluxo no sessionStorage e expõe o access token', () => {
    const lab = TestBed.inject(TokensLab);
    lab.guardar({
      origem: 'Authorization Code (lab-bff)',
      client: 'lab-bff',
      usuario: 'ana',
      tokens: {
        accessToken: 'a.b.c',
        idToken: null,
        refreshToken: null,
        tipo: 'Bearer',
        expiraEmSegundos: 300,
        refreshExpiraEmSegundos: null,
        escopo: 'openid',
      },
    });
    expect(lab.accessToken()).toBe('a.b.c');
    expect(lab.atual()?.obtidosEm).toMatch(/^\d{4}-\d{2}-\d{2}T/);
    expect(JSON.parse(sessionStorage.getItem('keycloak-lab:tokens') ?? '{}').usuario).toBe('ana');
    lab.limpar();
    expect(lab.atual()).toBeNull();
    expect(sessionStorage.getItem('keycloak-lab:tokens')).toBeNull();
  });
});
