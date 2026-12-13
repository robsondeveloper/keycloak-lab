import { HttpClient } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Audiencia,
  ChamadaApi,
  RecursoProtegido,
  Resultado,
  TokenServico,
  TokenTrocado,
} from '../../core/api/modelos';

@Service()
export class ServicosApi {
  private readonly http = inject(HttpClient);

  token() {
    return this.http.post<Resultado<TokenServico>>('/v1/servicos/token', null);
  }

  chamar(metodo: 'GET' | 'POST', recurso: RecursoProtegido, token: string | null) {
    return this.http.post<Resultado<ChamadaApi>>('/v1/servicos/chamar', { metodo, recurso, token });
  }

  audiencia() {
    return this.http.get<Resultado<Audiencia>>('/v1/servicos/audiencia');
  }

  ligarAudiencia(ligada: boolean) {
    return this.http.put<Resultado<Audiencia>>('/v1/servicos/audiencia', { ligada });
  }

  trocar(subjectToken: string, audiencia: string) {
    return this.http.post<Resultado<TokenTrocado>>('/v1/servicos/troca', {
      subjectToken,
      audiencia,
    });
  }
}
