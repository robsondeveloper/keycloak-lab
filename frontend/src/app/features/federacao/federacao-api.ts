import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  EntradaLdap,
  ProvedorLdap,
  Remocao,
  Resultado,
  Sincronizacao,
  TipoSincronizacao,
  Usuario,
  UsuariosFederados,
} from '../../core/api/modelos';

@Service()
export class FederacaoApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/v1/federacao';

  provedor() {
    return this.http.get<Resultado<ProvedorLdap>>(`${this.base}/provedor`);
  }

  ldap(uid: string) {
    const params = uid ? new HttpParams().set('uid', uid) : undefined;
    return this.http.get<Resultado<EntradaLdap[]>>(`${this.base}/ldap`, { params });
  }

  usuarios() {
    return this.http.get<Resultado<UsuariosFederados>>(`${this.base}/usuarios`);
  }

  sincronizar(tipo: TipoSincronizacao) {
    return this.http.post<Resultado<Sincronizacao>>(`${this.base}/sincronizar`, { tipo });
  }

  senha(usuario: string, novaSenha: string) {
    return this.http.post<Resultado<Usuario>>(`${this.base}/senha`, { usuario, novaSenha });
  }

  removerImportados() {
    return this.http.delete<Resultado<Remocao[]>>(`${this.base}/importados`);
  }
}
