import { Component, computed, inject, signal } from '@angular/core';
import {
  FormField,
  email,
  form,
  minLength,
  pattern,
  required,
  submit,
} from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Grupo, MapperDepartamento, Papel, TokenExemplo, Usuario } from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { TabelaClaims } from '../../../shared/ui/tabela-claims/tabela-claims';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { UsuariosApi } from '../usuarios-api';

interface NovoUsuarioForm {
  usuario: string;
  email: string;
  senha: string;
  grupo: string;
}

const CLIENTS_EXEMPLO = ['lab-bff', 'lab-spa', 'lab-dispositivo'];

@Component({
  selector: 'app-usuarios-page',
  imports: [PaginaCabecalho, TabelaEndpoints, TabelaClaims, FormField, RouterLink],
  templateUrl: './usuarios-page.html',
  styleUrl: './usuarios-page.scss',
  host: { class: 'pagina', 'data-tipo': 'usuario' },
})
export class UsuariosPage {
  private readonly api = inject(UsuariosApi);

  protected readonly clientsExemplo = CLIENTS_EXEMPLO;
  protected readonly usuarios = signal<Usuario[] | null>(null);
  protected readonly grupos = signal<Grupo[]>([]);
  protected readonly papeis = signal<Papel[]>([]);
  protected readonly mapper = signal<MapperDepartamento | null>(null);

  protected readonly idSelecionado = signal<string | null>(null);
  protected readonly selecionado = computed(
    () => this.usuarios()?.find((u) => u.id === this.idSelecionado()) ?? null,
  );
  protected readonly gruposDisponiveis = computed(() => {
    const atuais = new Set(this.selecionado()?.grupos ?? []);
    return this.grupos().filter((g) => !atuais.has(g.caminho));
  });
  protected readonly papeisDisponiveis = computed(() => {
    const atuais = new Set(this.selecionado()?.papeisRealm ?? []);
    return this.papeis().filter((p) => !atuais.has(p.nome));
  });

  protected readonly grupoParaEntrar = signal('');
  protected readonly papelParaDar = signal('');
  protected readonly departamento = signal('');
  protected readonly clientExemplo = signal('lab-bff');
  protected readonly tokenExemplo = signal<TokenExemplo | null>(null);
  protected readonly confirmandoExclusao = signal(false);

  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly novo = signal<NovoUsuarioForm>({
    usuario: '',
    email: '',
    senha: '',
    grupo: '/clientes',
  });
  protected readonly novoForm = form(this.novo, (n) => {
    required(n.usuario, { message: 'Informe o usuário' });
    pattern(n.usuario, /^[a-z0-9][a-z0-9._-]{1,39}$/, {
      message: 'Use 2 a 40 minúsculas, números, ponto, _ ou -',
    });
    required(n.email, { message: 'Informe o e-mail' });
    email(n.email, { message: 'E-mail inválido' });
    required(n.senha, { message: 'Informe a senha' });
    minLength(n.senha, 10, { message: 'Política do realm: no mínimo 10 caracteres' });
    pattern(n.senha, /\d/, { message: 'Política do realm: ao menos 1 dígito' });
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /admin/realms/lab/users',
      cli: 'kcadm.sh get users -r lab',
      descricao: 'Lista usuários (com federação, também importa do LDAP).',
    },
    {
      endpoint: 'POST /admin/realms/lab/users',
      cli: 'kcadm.sh create users -r lab -s username=… -s enabled=true',
      descricao: 'Cria o usuário; a senha vai em credentials ou depois em reset-password.',
    },
    {
      endpoint: 'PUT …/users/{id}/groups/{grupoId}',
      cli: 'kcadm.sh update users/{id}/groups/{grupoId} -r lab -n',
      descricao: 'Coloca no grupo: herda os papéis do grupo.',
    },
    {
      endpoint: 'POST …/users/{id}/role-mappings/realm',
      cli: 'kcadm.sh add-roles -r lab --uusername carla --rolename vendedor',
      descricao: 'Dá um papel do realm diretamente.',
    },
    {
      endpoint: 'GET …/clients/{id}/evaluate-scopes/generate-example-access-token',
      cli: 'kcadm.sh get clients/{id}/evaluate-scopes/generate-example-access-token -r lab -q userId=…',
      descricao: 'O token que SERIA emitido agora (o “Evaluate” do console).',
    },
    {
      endpoint: 'POST …/client-scopes/{id}/protocol-mappers/models',
      cli: 'kcadm.sh create client-scopes/{id}/protocol-mappers/models -r lab -f mapper.json',
      descricao: 'Cria um mapper: atributo do usuário → claim.',
    },
  ];

  constructor() {
    this.carregar();
    this.api.grupos().subscribe({ next: (r) => this.grupos.set(r.dados), error: () => undefined });
    this.api.papeis().subscribe({ next: (r) => this.papeis.set(r.dados), error: () => undefined });
    this.api
      .mapperDepartamento()
      .subscribe({ next: (r) => this.mapper.set(r.dados), error: () => undefined });
  }

  protected carregar(): void {
    this.api.listar().subscribe({
      next: (r) => {
        this.usuarios.set(r.dados);
        if (!this.selecionado()) {
          const padrao = r.dados.find((u) => u.usuario === 'carla') ?? r.dados[0];
          if (padrao) this.selecionar(padrao);
        }
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected selecionar(usuario: Usuario): void {
    this.idSelecionado.set(usuario.id);
    this.departamento.set(usuario.atributos['departamento']?.[0] ?? '');
    this.tokenExemplo.set(null);
    this.confirmandoExclusao.set(false);
    this.grupoParaEntrar.set('');
    this.papelParaDar.set('');
  }

  private atualizarUsuario(usuario: Usuario): void {
    this.usuarios.update((lista) => (lista ?? []).map((u) => (u.id === usuario.id ? usuario : u)));
  }

  private async executar(acao: () => Promise<void>): Promise<void> {
    this.erro.set(null);
    this.aviso.set(null);
    this.ocupado.set(true);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }

  protected valor(evento: Event): string {
    return (evento.target as HTMLInputElement | HTMLSelectElement).value;
  }

  protected entrarNoGrupo(): void {
    const u = this.selecionado();
    const grupo = this.grupos().find((g) => g.caminho === this.grupoParaEntrar());
    if (!u || !grupo) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.entrarNoGrupo(u.id, grupo.id));
      this.atualizarUsuario(r.dados);
      this.grupoParaEntrar.set('');
      this.aviso.set(
        `${u.usuario} entrou em ${grupo.caminho}${grupo.papeisRealm.length ? ' e herdou ' + grupo.papeisRealm.join(', ') : ''}. Gere um token para ver.`,
      );
      this.tokenExemplo.set(null);
    });
  }

  protected sairDoGrupo(caminho: string): void {
    const u = this.selecionado();
    const grupo = this.grupos().find((g) => g.caminho === caminho);
    if (!u || !grupo) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.sairDoGrupo(u.id, grupo.id));
      this.atualizarUsuario(r.dados);
      this.aviso.set(`${u.usuario} saiu de ${caminho}.`);
      this.tokenExemplo.set(null);
    });
  }

  protected darPapel(): void {
    const u = this.selecionado();
    const papel = this.papelParaDar();
    if (!u || !papel) return;
    const composto = this.papeis().find((p) => p.nome === papel);
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.darPapel(u.id, papel));
      this.atualizarUsuario(r.dados);
      this.papelParaDar.set('');
      this.aviso.set(
        composto?.composto
          ? `${u.usuario} agora é ${papel}, um papel composto: no token vêm também ${composto.compostos.join(', ')}.`
          : `${u.usuario} agora tem o papel ${papel}.`,
      );
      this.tokenExemplo.set(null);
    });
  }

  protected tirarPapel(papel: string): void {
    const u = this.selecionado();
    if (!u) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.tirarPapel(u.id, papel));
      this.atualizarUsuario(r.dados);
      this.aviso.set(
        `Papel ${papel} removido de ${u.usuario} (papéis herdados de grupos continuam).`,
      );
      this.tokenExemplo.set(null);
    });
  }

  protected salvarDepartamento(): void {
    const u = this.selecionado();
    if (!u) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.atributos(u.id, this.departamento().trim()));
      this.atualizarUsuario(r.dados);
      this.aviso.set(
        this.mapper()?.ligado
          ? `Atributo salvo. O mapper está ligado: gere um token e procure o claim departamento.`
          : `Atributo salvo, mas ainda não vai para o token: ligue o mapper abaixo.`,
      );
      this.tokenExemplo.set(null);
    });
  }

  protected gerarToken(): void {
    const u = this.selecionado();
    if (!u) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.tokenExemplo(u.id, this.clientExemplo()));
      this.tokenExemplo.set(r.dados);
    });
  }

  protected alternarMapper(): void {
    const m = this.mapper();
    if (!m) return;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.ligarMapperDepartamento(!m.ligado));
      this.mapper.set(r.dados);
      this.tokenExemplo.set(null);
      this.aviso.set(
        r.dados.ligado
          ? 'Mapper criado: departamento vai para o access token.'
          : 'Mapper removido.',
      );
    });
  }

  protected excluir(): void {
    const u = this.selecionado();
    if (!u) return;
    if (!this.confirmandoExclusao()) {
      this.confirmandoExclusao.set(true);
      return;
    }
    this.confirmandoExclusao.set(false);
    void this.executar(async () => {
      await firstValueFrom(this.api.excluir(u.id));
      this.usuarios.update((lista) => (lista ?? []).filter((x) => x.id !== u.id));
      this.idSelecionado.set(null);
      this.aviso.set(
        u.origem === 'LDAP'
          ? `Cópia local de ${u.usuario} apagada. Ele continua no LDAP e volta na próxima listagem ou sincronização.`
          : `${u.usuario} excluído. O Preparar recria os usuários do lab.`,
      );
    });
  }

  protected criar(evento: Event): void {
    evento.preventDefault();
    submit(this.novoForm, async () => {
      const n = this.novo();
      await this.executar(async () => {
        const r = await firstValueFrom(
          this.api.criar({
            usuario: n.usuario,
            email: n.email,
            senha: n.senha,
            grupo: n.grupo || null,
          }),
        );
        this.usuarios.update((lista) => [...(lista ?? []), r.dados]);
        this.selecionar(r.dados);
        this.novo.set({ usuario: '', email: '', senha: '', grupo: '/clientes' });
        this.aviso.set(`Usuário ${r.dados.usuario} criado. Ele já pode logar no módulo 3.`);
      });
      return undefined;
    });
  }
}
