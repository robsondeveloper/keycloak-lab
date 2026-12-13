import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  AnatomiaToken,
  ClienteComRefresh,
  Introspeccao,
  RespostaHttp,
  Resultado,
  Revogacao,
  TipoTokenRevogado,
  TokensRenovados,
  UrlNavegador,
} from '../../core/api/modelos';

@Service()
export class TokensApi {
  private readonly http = inject(HttpClient);

  decodificar(token: string) {
    return this.http.post<Resultado<AnatomiaToken>>('/v1/tokens/decodificar', { token });
  }

  introspectar(token: string) {
    return this.http.post<Resultado<Introspeccao>>('/v1/tokens/introspectar', { token });
  }

  userinfo(token: string) {
    return this.http.post<Resultado<RespostaHttp>>('/v1/tokens/userinfo', { token });
  }

  renovar(refreshToken: string, client: ClienteComRefresh) {
    return this.http.post<Resultado<TokensRenovados>>('/v1/tokens/renovar', {
      refreshToken,
      client,
    });
  }

  revogar(token: string, tipo: TipoTokenRevogado, client: ClienteComRefresh) {
    return this.http.post<Resultado<Revogacao>>('/v1/tokens/revogar', { token, tipo, client });
  }

  logout(idToken: string) {
    return this.http.post<Resultado<UrlNavegador>>('/v1/tokens/logout', { idToken });
  }
}
