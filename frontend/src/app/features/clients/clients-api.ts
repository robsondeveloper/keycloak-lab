import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { Cliente, Resultado, Segredo } from '../../core/api/modelos';

@Service()
export class ClientsApi {
  private readonly http = inject(HttpClient);

  private url(clientId: string, resto = ''): string {
    return `/v1/clients/${encodeURIComponent(clientId)}${resto}`;
  }

  listar() {
    return this.http.get<Resultado<Cliente[]>>('/v1/clients');
  }

  buscar(clientId: string) {
    return this.http.get<Resultado<Cliente>>(this.url(clientId));
  }

  redirectUris(clientId: string, redirectUris: string[]) {
    return this.http.put<Resultado<Cliente>>(this.url(clientId, '/redirect-uris'), {
      redirectUris,
    });
  }

  segredo(clientId: string) {
    return this.http.get<Resultado<Segredo>>(this.url(clientId, '/segredo'));
  }

  rotacionar(clientId: string) {
    return this.http.post<Resultado<Segredo>>(this.url(clientId, '/segredo'), null);
  }

  restaurar(clientId: string) {
    return this.http.post<Resultado<Segredo>>(this.url(clientId, '/segredo/restaurar'), null);
  }
}
