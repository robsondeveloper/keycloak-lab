import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { IniciarFluxo, InicioFluxo, Resultado, ResultadoFluxo } from '../../core/api/modelos';

@Service()
export class FluxosApi {
  private readonly http = inject(HttpClient);

  iniciar(pedido: IniciarFluxo) {
    return this.http.post<Resultado<InicioFluxo>>('/v1/fluxos/codigo/iniciar', pedido);
  }

  consultar(state: string) {
    return this.http.get<Resultado<ResultadoFluxo>>(
      `/v1/fluxos/codigo/${encodeURIComponent(state)}`,
    );
  }

  repetir(state: string) {
    return this.http.post<Resultado<ResultadoFluxo>>(
      `/v1/fluxos/codigo/${encodeURIComponent(state)}/repetir`,
      null,
    );
  }

  /** Simula o Keycloak voltando ao callback com um state que o backend não emitiu (via XHR, sem seguir o 302). */
  callbackAdulterado(state: string) {
    const params = new HttpParams().set('code', 'code-qualquer').set('state', state);
    return this.http.get<unknown>('/v1/fluxos/callback', { params });
  }
}
