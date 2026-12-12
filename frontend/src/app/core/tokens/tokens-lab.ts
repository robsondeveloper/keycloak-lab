import { Service, computed, signal } from '@angular/core';
import { Tokens } from '../api/modelos';

/** Os últimos tokens obtidos num fluxo do lab (código, dispositivo ou renovação). */
export interface TokensGuardados {
  /** De onde vieram, para o aluno saber o que está analisando. */
  origem: string;
  /** Client que recebeu os tokens: o refresh token só vale para ele. */
  client: string;
  usuario: string | null;
  tokens: Tokens;
  obtidosEm: string;
}

const CHAVE = 'keycloak-lab:tokens';

/**
 * Guarda os tokens do último fluxo para as outras páginas (Anatomia, Serviços, Console).
 * Fica no sessionStorage porque o login no Keycloak recarrega a página inteira.
 * Só num laboratório: em produção, tokens não ficam no armazenamento do navegador.
 */
@Service()
export class TokensLab {
  private readonly _atual = signal<TokensGuardados | null>(ler());

  readonly atual = this._atual.asReadonly();
  readonly accessToken = computed(() => this._atual()?.tokens.accessToken ?? null);

  guardar(guardados: Omit<TokensGuardados, 'obtidosEm'>): void {
    const novo: TokensGuardados = { ...guardados, obtidosEm: new Date().toISOString() };
    this._atual.set(novo);
    try {
      sessionStorage.setItem(CHAVE, JSON.stringify(novo));
    } catch {
      // armazenamento indisponível: fica só em memória
    }
  }

  limpar(): void {
    this._atual.set(null);
    try {
      sessionStorage.removeItem(CHAVE);
    } catch {
      // nada a fazer
    }
  }
}

function ler(): TokensGuardados | null {
  try {
    const texto = typeof sessionStorage === 'undefined' ? null : sessionStorage.getItem(CHAVE);
    return texto ? (JSON.parse(texto) as TokensGuardados) : null;
  } catch {
    return null;
  }
}
