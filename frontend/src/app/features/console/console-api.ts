import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { ConsoleRequest, ConsoleResposta, Resultado } from '../../core/api/modelos';

@Service()
export class ConsoleApi {
  private readonly http = inject(HttpClient);

  executar(pedido: ConsoleRequest) {
    return this.http.post<Resultado<ConsoleResposta>>('/v1/console', pedido);
  }
}
