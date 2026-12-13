import { Component, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { firstValueFrom } from 'rxjs';
import { ConsoleResposta, FormatoConsole, MetodoConsole } from '../../../core/api/modelos';
import { TokensLab } from '../../../core/tokens/tokens-lab';
import { mensagemDeErro } from '../../../core/util/erros';
import { faixaStatus, mascarar } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { ConsoleApi } from '../console-api';

interface PedidoConsole {
  metodo: MetodoConsole;
  caminho: string;
  formato: FormatoConsole;
  corpo: string;
  token: string;
}

interface Exemplo {
  rotulo: string;
  pedido: Omit<PedidoConsole, 'token'>;
  /** Usa o access token do último login no lugar do admin. */
  comToken?: boolean;
}

interface Historico {
  pedido: PedidoConsole;
  status: number;
}

const EXEMPLOS: Exemplo[] = [
  {
    rotulo: 'Usuários com “a”',
    pedido: {
      metodo: 'GET',
      caminho: '/admin/realms/lab/users?search=a',
      formato: 'JSON',
      corpo: '',
    },
  },
  {
    rotulo: 'Contar usuários',
    pedido: { metodo: 'GET', caminho: '/admin/realms/lab/users/count', formato: 'JSON', corpo: '' },
  },
  {
    rotulo: 'Client lab-bff',
    pedido: {
      metodo: 'GET',
      caminho: '/admin/realms/lab/clients?clientId=lab-bff',
      formato: 'JSON',
      corpo: '',
    },
  },
  {
    rotulo: 'Papéis do realm',
    pedido: { metodo: 'GET', caminho: '/admin/realms/lab/roles', formato: 'JSON', corpo: '' },
  },
  {
    rotulo: 'Grupos',
    pedido: { metodo: 'GET', caminho: '/admin/realms/lab/groups', formato: 'JSON', corpo: '' },
  },
  {
    rotulo: 'Últimos logins',
    pedido: {
      metodo: 'GET',
      caminho: '/admin/realms/lab/events?type=LOGIN&max=10',
      formato: 'JSON',
      corpo: '',
    },
  },
  {
    rotulo: 'Fluxos de autenticação',
    pedido: {
      metodo: 'GET',
      caminho: '/admin/realms/lab/authentication/flows',
      formato: 'JSON',
      corpo: '',
    },
  },
  {
    rotulo: 'Discovery',
    pedido: {
      metodo: 'GET',
      caminho: '/realms/lab/.well-known/openid-configuration',
      formato: 'JSON',
      corpo: '',
    },
  },
  {
    rotulo: 'UserInfo (token do login)',
    pedido: {
      metodo: 'GET',
      caminho: '/realms/lab/protocol/openid-connect/userinfo',
      formato: 'JSON',
      corpo: '',
    },
    comToken: true,
  },
  {
    rotulo: 'Admin API com token de usuário',
    pedido: { metodo: 'GET', caminho: '/admin/realms/lab/users', formato: 'JSON', corpo: '' },
    comToken: true,
  },
  {
    rotulo: 'Atualizar e-mail da carla (busque o id antes)',
    pedido: {
      metodo: 'PUT',
      caminho: '/admin/realms/lab/users/ID-DA-CARLA',
      formato: 'JSON',
      corpo: '{\n  "email": "carla.nova@lab.local"\n}',
    },
  },
  {
    rotulo: 'Bloqueado: apagar o realm',
    pedido: { metodo: 'DELETE', caminho: '/admin/realms/lab', formato: 'JSON', corpo: '' },
  },
];

const METODOS: MetodoConsole[] = ['GET', 'POST', 'PUT', 'DELETE'];

@Component({
  selector: 'app-console-page',
  imports: [PaginaCabecalho, TabelaEndpoints, VisorJson, FormField],
  templateUrl: './console-page.html',
  styleUrl: './console-page.scss',
  host: { class: 'pagina', 'data-tipo': 'api' },
})
export class ConsolePage {
  private readonly api = inject(ConsoleApi);
  protected readonly tokensLab = inject(TokensLab);

  protected readonly exemplos = EXEMPLOS;
  protected readonly metodos = METODOS;
  protected readonly faixaStatus = faixaStatus;
  protected readonly mascarar = mascarar;

  protected readonly pedido = signal<PedidoConsole>({ ...EXEMPLOS[0].pedido, token: '' });
  protected readonly pedidoForm = form(this.pedido, (p) => {
    required(p.caminho, { message: 'Informe o caminho' });
    pattern(p.caminho, /^\/(admin|realms)\/\S*$/, {
      message: 'Comece com /admin/ ou /realms/ (ex.: /admin/realms/lab/users)',
    });
    pattern(p.token, /^$|^[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]*$/, {
      message: 'Cole um JWT (três partes separadas por ponto) ou deixe vazio',
    });
  });

  protected readonly resposta = signal<ConsoleResposta | null>(null);
  protected readonly historico = signal<Historico[]>([]);
  protected readonly erro = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST /realms/master/protocol/openid-connect/token',
      cli: 'kcadm.sh config credentials --server http://localhost:28400 --realm master --user admin',
      descricao:
        'Token do admin (client admin-cli). O kcadm.sh guarda em ~/.keycloak/kcadm.config.',
    },
    {
      endpoint: 'GET /admin/realms/lab/users?search=a',
      cli: 'kcadm.sh get users -r lab -q search=a',
      descricao: 'Busca por nome, e-mail ou usuário.',
    },
    {
      endpoint: 'PUT /admin/realms/lab/users/{id}',
      cli: 'kcadm.sh update users/{id} -r lab -s email=…',
      descricao: 'Atualiza campos do usuário.',
    },
    {
      endpoint: 'GET /admin/realms/lab/roles',
      cli: 'kcadm.sh get roles -r lab',
      descricao: 'Papéis do realm.',
    },
    {
      endpoint: 'GET /realms/lab/protocol/openid-connect/userinfo',
      cli: 'curl -H "Authorization: Bearer eyJ…" …/userinfo',
      descricao: 'Endpoint de protocolo: aceita o token de um usuário.',
    },
  ];

  protected usarExemplo(exemplo: Exemplo): void {
    this.pedido.set({
      ...exemplo.pedido,
      token: exemplo.comToken ? (this.tokensLab.accessToken() ?? '') : '',
    });
    this.resposta.set(null);
    this.erro.set(
      exemplo.comToken && !this.tokensLab.accessToken()
        ? 'Este exemplo usa o access token do último login: faça login no módulo 3 antes.'
        : null,
    );
  }

  protected usarTokenDoLogin(): void {
    this.pedido.update((p) => ({ ...p, token: this.tokensLab.accessToken() ?? '' }));
  }

  protected repetir(item: Historico): void {
    this.pedido.set({ ...item.pedido });
    this.resposta.set(null);
  }

  protected executar(evento: Event): void {
    evento.preventDefault();
    submit(this.pedidoForm, async () => {
      const p = this.pedido();
      this.erro.set(null);
      this.resposta.set(null);
      this.ocupado.set(true);
      try {
        const r = await firstValueFrom(
          this.api.executar({
            metodo: p.metodo,
            caminho: p.caminho.trim(),
            formato: p.formato,
            corpo: p.metodo === 'GET' || p.metodo === 'DELETE' || !p.corpo.trim() ? null : p.corpo,
            token: p.token.trim() || null,
          }),
        );
        this.resposta.set(r.dados);
        this.historico.update((lista) =>
          [{ pedido: { ...p }, status: r.dados.status }, ...lista].slice(0, 10),
        );
      } catch (e) {
        this.erro.set(mensagemDeErro(e));
      } finally {
        this.ocupado.set(false);
      }
      return undefined;
    });
  }
}
