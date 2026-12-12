import { Claims } from '../api/modelos';

export interface PartesJwt {
  cabecalho: string;
  payload: string;
  assinatura: string;
}

/** Separa um JWS compacto (cabeçalho.payload.assinatura). Devolve null se não tiver 3 partes. */
export function partesJwt(token: string | null | undefined): PartesJwt | null {
  const partes = (token ?? '').trim().split('.');
  if (partes.length !== 3 || partes.some((p) => !/^[A-Za-z0-9_-]*$/.test(p))) return null;
  return { cabecalho: partes[0], payload: partes[1], assinatura: partes[2] };
}

export function base64UrlParaTexto(parte: string): string {
  const base64 = parte.replace(/-/g, '+').replace(/_/g, '/');
  const completo = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
  const bytes = Uint8Array.from(atob(completo), (c) => c.charCodeAt(0));
  return new TextDecoder().decode(bytes);
}

export function bytesParaBase64Url(bytes: Uint8Array): string {
  let binario = '';
  bytes.forEach((b) => (binario += String.fromCharCode(b)));
  return btoa(binario).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

export function textoParaBase64Url(texto: string): string {
  return bytesParaBase64Url(new TextEncoder().encode(texto));
}

/** PKCE S256: BASE64URL(SHA-256(code_verifier)), calculado no navegador. */
export async function desafioS256(codeVerifier: string): Promise<string> {
  const hash = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(codeVerifier));
  return bytesParaBase64Url(new Uint8Array(hash));
}

/** Decodifica o payload no navegador (sem validar nada: decodificar não é verificar). */
export function payloadJwt(token: string | null | undefined): Claims | null {
  const partes = partesJwt(token);
  if (!partes) return null;
  try {
    const valor: unknown = JSON.parse(base64UrlParaTexto(partes.payload));
    return typeof valor === 'object' && valor !== null ? (valor as Claims) : null;
  } catch {
    return null;
  }
}

/**
 * Simula um atacante: altera o payload (vira "gerente" e troca o usuário) e mantém a assinatura
 * original. O JSON continua válido, mas a assinatura não confere mais.
 */
export function adulterarJwt(token: string): string | null {
  const partes = partesJwt(token);
  const payload = payloadJwt(token);
  if (!partes || !payload) return null;
  const realm = (payload['realm_access'] as { roles?: unknown } | undefined) ?? {};
  const papeis = Array.isArray(realm.roles) ? (realm.roles as string[]) : [];
  const adulterado: Claims = {
    ...payload,
    preferred_username: 'mallory',
    realm_access: { ...realm, roles: [...new Set([...papeis, 'gerente'])] },
  };
  return `${partes.cabecalho}.${textoParaBase64Url(JSON.stringify(adulterado))}.${partes.assinatura}`;
}

/** Claims cujo valor é uma data em segundos desde a época. */
export const CLAIMS_DE_DATA = new Set(['exp', 'iat', 'nbf', 'auth_time', 'updated_at']);

/** O que cada claim comum significa — mostrado ao lado do valor nas tabelas de claims. */
export const EXPLICACAO_CLAIMS: Readonly<Record<string, string>> = {
  iss: 'Issuer: quem emitiu. A API confere com o issuer esperado (http://localhost:28400/realms/lab).',
  sub: 'Subject: id estável do usuário (ou da conta de serviço) no realm.',
  aud: 'Audience: para quem o token foi feito. A API só aceita tokens com o próprio nome aqui.',
  azp: 'Authorized party: o client que pediu o token.',
  exp: 'Expira em: depois disso o token não vale mais.',
  iat: 'Emitido em.',
  nbf: 'Não vale antes de.',
  auth_time: 'Quando a pessoa digitou a senha de fato (pode ser anterior ao iat, com SSO).',
  jti: 'Id único deste token.',
  typ: 'Tipo no Keycloak: Bearer (access), ID ou Refresh.',
  sid: 'Id da sessão SSO no Keycloak. O backchannel logout usa o mesmo sid.',
  nonce: 'Valor aleatório enviado no pedido de login e devolvido no ID token (contra replay).',
  acr: 'Nível de autenticação alcançado (1 = senha, 2 = senha + OTP neste lab).',
  scope: 'Escopos concedidos.',
  session_state: 'Estado da sessão (legado, o mesmo que sid).',
  preferred_username: 'Nome de login.',
  email: 'E-mail.',
  email_verified: 'Se o e-mail foi confirmado.',
  name: 'Nome completo.',
  given_name: 'Prenome.',
  family_name: 'Sobrenome.',
  realm_access: 'Papéis do realm (cliente, vendedor, gerente…).',
  resource_access: 'Papéis de client, por client (lab-api: pedidos:ler…).',
  'allowed-origins': 'Origens liberadas para CORS (web origins do client).',
  departamento: 'Atributo do usuário colocado no token por um protocol mapper (módulo 7).',
  client_id: 'Client da conta de serviço (client credentials).',
  clientHost: 'IP de quem pediu o token (client credentials).',
  at_hash: 'Hash do access token, liga o ID token ao access token emitido junto.',
};
