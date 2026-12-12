import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  EventoAdmin,
  EventoLogin,
  LogoutRecebido,
  Remocao,
  Resultado,
  Sessao,
} from '../../core/api/modelos';

export const URL_FLUXO_BACKCHANNEL = '/v1/eventos/backchannel/fluxo';

@Service()
export class EventosApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/v1/eventos';

  login(tipo: string, usuario: string, max = 50) {
    let params = new HttpParams().set('max', max);
    if (tipo) params = params.set('tipo', tipo);
    if (usuario) params = params.set('usuario', usuario);
    return this.http.get<Resultado<EventoLogin[]>>(`${this.base}/login`, { params });
  }

  admin(max = 50) {
    return this.http.get<Resultado<EventoAdmin[]>>(`${this.base}/admin`, {
      params: new HttpParams().set('max', max),
    });
  }

  sessoes() {
    return this.http.get<Resultado<Sessao[]>>(`${this.base}/sessoes`);
  }

  encerrarSessao(id: string) {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/sessoes/${encodeURIComponent(id)}`);
  }

  logoutUsuario(usuario: string) {
    return this.http.post<Resultado<Remocao>>(
      `${this.base}/usuarios/${encodeURIComponent(usuario)}/logout`,
      null,
    );
  }

  backchannel() {
    return this.http.get<Resultado<LogoutRecebido[]>>(`${this.base}/backchannel`);
  }

  limparBackchannel() {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/backchannel`);
  }
}
