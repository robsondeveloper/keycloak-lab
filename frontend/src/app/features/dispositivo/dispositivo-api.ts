import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { ConsultaDispositivo, InicioDispositivo, Resultado } from '../../core/api/modelos';

@Service()
export class DispositivoApi {
  private readonly http = inject(HttpClient);

  iniciar(escopo: string) {
    return this.http.post<Resultado<InicioDispositivo>>('/v1/dispositivo/iniciar', { escopo });
  }

  consultar(id: string) {
    return this.http.post<Resultado<ConsultaDispositivo>>(
      `/v1/dispositivo/${encodeURIComponent(id)}/consultar`,
      null,
    );
  }
}
