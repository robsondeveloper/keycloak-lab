import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  AcaoRequerida,
  Email,
  EmailResumo,
  EnvioEmail,
  FluxoStepUp,
  ForcaBruta,
  Remocao,
  Resultado,
  SegurancaUsuario,
} from '../../core/api/modelos';

@Service()
export class AutenticacaoApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/v1/autenticacao';

  enviarAcoes(usuario: string, acoes: string[], validadeSegundos: number) {
    return this.http.post<Resultado<EnvioEmail>>(`${this.base}/acoes-email`, {
      usuario,
      acoes,
      validadeSegundos,
    });
  }

  emails(para = '') {
    const params = para ? new HttpParams().set('para', para) : undefined;
    return this.http.get<Resultado<EmailResumo[]>>(`${this.base}/emails`, { params });
  }

  email(id: string) {
    return this.http.get<Resultado<Email>>(`${this.base}/emails/${encodeURIComponent(id)}`);
  }

  limparEmails() {
    return this.http.delete<Resultado<Remocao>>(`${this.base}/emails`);
  }

  forcaBruta(usuario: string) {
    return this.http.get<Resultado<ForcaBruta>>(
      `${this.base}/forca-bruta/${encodeURIComponent(usuario)}`,
    );
  }

  desbloquear(usuario: string) {
    return this.http.delete<Resultado<ForcaBruta>>(
      `${this.base}/forca-bruta/${encodeURIComponent(usuario)}`,
    );
  }

  acoesRequeridas() {
    return this.http.get<Resultado<AcaoRequerida[]>>(`${this.base}/acoes-requeridas`);
  }

  configurarAcao(alias: string, habilitada: boolean, padrao: boolean) {
    return this.http.put<Resultado<AcaoRequerida>>(
      `${this.base}/acoes-requeridas/${encodeURIComponent(alias)}`,
      { habilitada, padrao },
    );
  }

  seguranca(usuario: string) {
    return this.http.get<Resultado<SegurancaUsuario>>(
      `${this.base}/usuarios/${encodeURIComponent(usuario)}`,
    );
  }

  definirAcoes(usuario: string, acoes: string[]) {
    return this.http.put<Resultado<SegurancaUsuario>>(
      `${this.base}/usuarios/${encodeURIComponent(usuario)}/acoes`,
      { acoes },
    );
  }

  removerCredencial(usuario: string, id: string) {
    return this.http.delete<Resultado<SegurancaUsuario>>(
      `${this.base}/usuarios/${encodeURIComponent(usuario)}/credenciais/${encodeURIComponent(id)}`,
    );
  }

  stepUp() {
    return this.http.get<Resultado<FluxoStepUp>>(`${this.base}/step-up`);
  }
}
