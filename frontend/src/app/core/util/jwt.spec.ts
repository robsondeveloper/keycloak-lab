import {
  adulterarJwt,
  base64UrlParaTexto,
  bytesParaBase64Url,
  desafioS256,
  partesJwt,
  payloadJwt,
  textoParaBase64Url,
} from './jwt';

function jwt(cabecalho: object, payload: object, assinatura = 'assinatura-qualquer'): string {
  return `${textoParaBase64Url(JSON.stringify(cabecalho))}.${textoParaBase64Url(JSON.stringify(payload))}.${assinatura}`;
}

describe('jwt', () => {
  const token = jwt(
    { alg: 'RS256', typ: 'JWT', kid: 'k1' },
    {
      sub: '123',
      preferred_username: 'carla',
      realm_access: { roles: ['cliente'] },
      nome: 'Conceição',
    },
  );

  it('separa as três partes e recusa o que não é JWS compacto', () => {
    expect(partesJwt(token)?.assinatura).toBe('assinatura-qualquer');
    expect(partesJwt('a.b')).toBeNull();
    expect(partesJwt('a.b.c.d')).toBeNull();
    expect(partesJwt('a.b+c.d')).toBeNull();
    expect(partesJwt(null)).toBeNull();
  });

  it('codifica e decodifica base64url com UTF-8, sem padding', () => {
    const codificado = textoParaBase64Url('ação ✓');
    expect(codificado).not.toContain('=');
    expect(codificado).not.toMatch(/[+/]/);
    expect(base64UrlParaTexto(codificado)).toBe('ação ✓');
    expect(bytesParaBase64Url(new Uint8Array([0xfb, 0xff]))).toBe('-_8');
  });

  it('decodifica o payload no navegador (sem validar)', () => {
    expect(payloadJwt(token)?.['preferred_username']).toBe('carla');
    expect(payloadJwt(token)?.['nome']).toBe('Conceição');
    expect(payloadJwt('nao.e.jwt')).toBeNull();
  });

  it('adultera o payload mantendo cabeçalho e assinatura originais', () => {
    const adulterado = adulterarJwt(token);
    expect(adulterado).not.toBeNull();
    const partesOriginais = partesJwt(token);
    const partesAdulteradas = partesJwt(adulterado);
    expect(partesAdulteradas?.cabecalho).toBe(partesOriginais?.cabecalho);
    expect(partesAdulteradas?.assinatura).toBe(partesOriginais?.assinatura);
    expect(partesAdulteradas?.payload).not.toBe(partesOriginais?.payload);
    const payload = payloadJwt(adulterado);
    expect(payload?.['preferred_username']).toBe('mallory');
    expect((payload?.['realm_access'] as { roles: string[] }).roles).toEqual([
      'cliente',
      'gerente',
    ]);
    expect(adulterarJwt('lixo')).toBeNull();
  });

  it('calcula o code_challenge S256 do vetor de teste da RFC 7636', async () => {
    await expect(desafioS256('dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk')).resolves.toBe(
      'E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM',
    );
  });
});
