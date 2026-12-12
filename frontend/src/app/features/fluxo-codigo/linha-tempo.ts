import { Chamada } from '../../core/api/modelos';

/**
 * Explica uma etapa da linha do tempo do fluxo de código pelo alvo, pelo caminho e pela posição:
 * authorize (NAVEGADOR) → callback (NAVEGADOR) → troca do code (KEYCLOAK) → repetições.
 */
export function explicarEtapa(chamada: Pick<Chamada, 'alvo' | 'caminho'>, indice: number): string {
  if (chamada.alvo === 'NAVEGADOR' && chamada.caminho.includes('/protocol/openid-connect/auth')) {
    return 'O navegador vai à tela de login do Keycloak com client_id, redirect_uri, state, nonce e code_challenge.';
  }
  if (chamada.alvo === 'NAVEGADOR') {
    return 'Depois do login, o Keycloak devolve o navegador ao callback com code, state e iss. O backend confere state e iss.';
  }
  if (chamada.alvo === 'KEYCLOAK' && chamada.caminho.includes('/openid-connect/token')) {
    return indice > 2
      ? 'Mesmo code enviado de novo: o Keycloak recusa, o code é de uso único.'
      : 'Canal de trás: o backend troca o code + code_verifier (e o segredo, no lab-bff) por tokens.';
  }
  return '';
}
