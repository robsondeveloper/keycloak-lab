import { HttpClient, HttpParams } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import {
  Grupo,
  MapperDepartamento,
  NovoUsuario,
  Papel,
  Remocao,
  Resultado,
  TokenExemplo,
  Usuario,
} from '../../core/api/modelos';

@Service()
export class UsuariosApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/v1/usuarios';

  private url(id: string, resto = ''): string {
    return `${this.base}/${encodeURIComponent(id)}${resto}`;
  }

  listar() {
    return this.http.get<Resultado<Usuario[]>>(this.base);
  }

  criar(novo: NovoUsuario) {
    return this.http.post<Resultado<Usuario>>(this.base, novo);
  }

  excluir(id: string) {
    return this.http.delete<Resultado<Remocao>>(this.url(id));
  }

  grupos() {
    return this.http.get<Resultado<Grupo[]>>(`${this.base}/grupos`);
  }

  papeis() {
    return this.http.get<Resultado<Papel[]>>(`${this.base}/papeis`);
  }

  entrarNoGrupo(id: string, grupoId: string) {
    return this.http.put<Resultado<Usuario>>(
      this.url(id, `/grupos/${encodeURIComponent(grupoId)}`),
      null,
    );
  }

  sairDoGrupo(id: string, grupoId: string) {
    return this.http.delete<Resultado<Usuario>>(
      this.url(id, `/grupos/${encodeURIComponent(grupoId)}`),
    );
  }

  darPapel(id: string, papel: string) {
    return this.http.post<Resultado<Usuario>>(this.url(id, '/papeis'), { papel });
  }

  tirarPapel(id: string, papel: string) {
    return this.http.delete<Resultado<Usuario>>(
      this.url(id, `/papeis/${encodeURIComponent(papel)}`),
    );
  }

  atributos(id: string, departamento: string) {
    return this.http.put<Resultado<Usuario>>(this.url(id, '/atributos'), { departamento });
  }

  tokenExemplo(id: string, client: string) {
    return this.http.get<Resultado<TokenExemplo>>(this.url(id, '/token-exemplo'), {
      params: new HttpParams().set('client', client),
    });
  }

  mapperDepartamento() {
    return this.http.get<Resultado<MapperDepartamento>>(`${this.base}/mapper-departamento`);
  }

  ligarMapperDepartamento(ligado: boolean) {
    return this.http.put<Resultado<MapperDepartamento>>(`${this.base}/mapper-departamento`, {
      ligado,
    });
  }
}
