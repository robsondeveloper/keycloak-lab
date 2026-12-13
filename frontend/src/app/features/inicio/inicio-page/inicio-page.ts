import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Credenciais, Preparacao, SituacaoPasso, Status } from '../../../core/api/modelos';
import { ServidorStatus } from '../../../core/api/servidor-status';
import { MODULOS } from '../../../core/modulos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarSegundos, mascarar } from '../../../core/util/formatos';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { TipoTag } from '../../../shared/ui/tipo-tag/tipo-tag';
import { VisorJson } from '../../../shared/ui/visor-json/visor-json';
import { SistemaApi } from '../sistema-api';

const ROTULO_SITUACAO: Record<SituacaoPasso, string> = {
  CRIADO: 'criado',
  JA_EXISTIA: 'já existia',
  ATUALIZADO: 'atualizado',
};

interface LinhaDiscovery {
  campo: string;
  url: string;
  uso: string;
}

@Component({
  selector: 'app-inicio-page',
  imports: [PaginaCabecalho, TabelaEndpoints, TipoTag, RouterLink, BotaoCopiar, VisorJson],
  templateUrl: './inicio-page.html',
  styleUrl: './inicio-page.scss',
  host: { class: 'pagina', 'data-tipo': 'sistema' },
})
export class InicioPage {
  private readonly api = inject(SistemaApi);
  private readonly servidor = inject(ServidorStatus);

  protected readonly modulos = MODULOS.filter((m) => m.rota !== '');
  protected readonly status = signal<Status | null>(null);
  protected readonly carregando = signal(false);
  protected readonly ocupado = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly preparacao = signal<{ titulo: string; dados: Preparacao } | null>(null);
  protected readonly confirmandoRecriar = signal(false);

  protected readonly credenciais = signal<Credenciais | null>(null);
  protected readonly senhasVisiveis = signal(false);

  protected readonly rotuloSituacao = ROTULO_SITUACAO;
  protected readonly mascarar = mascarar;
  protected readonly formatarSegundos = formatarSegundos;

  protected readonly resumoPreparacao = computed(() => {
    const p = this.preparacao();
    if (!p) return null;
    const contar = (s: SituacaoPasso) => p.dados.passos.filter((x) => x.situacao === s).length;
    return {
      criados: contar('CRIADO'),
      atualizados: contar('ATUALIZADO'),
      existiam: contar('JA_EXISTIA'),
    };
  });

  /** Os endpoints do discovery que o resto do lab usa, com o papel de cada um. */
  protected readonly linhasDiscovery = computed<LinhaDiscovery[]>(() => {
    const d = this.status()?.discovery;
    if (!d) return [];
    return [
      {
        campo: 'issuer',
        url: d.issuer,
        uso: 'Identidade do emissor: vai no claim iss de todo token.',
      },
      {
        campo: 'authorization_endpoint',
        url: d.authorizationEndpoint,
        uso: 'Onde o navegador faz login (módulo 3).',
      },
      {
        campo: 'token_endpoint',
        url: d.tokenEndpoint,
        uso: 'Onde o backend troca code, credenciais ou refresh por tokens.',
      },
      {
        campo: 'jwks_uri',
        url: d.jwksUri,
        uso: 'Chaves públicas para validar a assinatura (módulo 4).',
      },
      {
        campo: 'userinfo_endpoint',
        url: d.userinfoEndpoint,
        uso: 'Claims do usuário a partir de um access token.',
      },
      {
        campo: 'introspection_endpoint',
        url: d.introspectionEndpoint,
        uso: 'Pergunta ao Keycloak se um token ainda vale.',
      },
      {
        campo: 'revocation_endpoint',
        url: d.revocationEndpoint,
        uso: 'Revoga refresh/access token.',
      },
      {
        campo: 'end_session_endpoint',
        url: d.endSessionEndpoint,
        uso: 'Logout iniciado pela aplicação.',
      },
      {
        campo: 'device_authorization_endpoint',
        url: d.deviceAuthorizationEndpoint,
        uso: 'Início do fluxo de dispositivo (módulo 6).',
      },
    ];
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'GET /realms/lab/.well-known/openid-configuration',
      cli: 'curl -s http://localhost:28400/realms/lab/.well-known/openid-configuration',
      descricao: 'Discovery document: issuer, endpoints, grant types e algoritmos. Público.',
    },
    {
      endpoint: 'GET /realms/lab',
      cli: 'curl -s http://localhost:28400/realms/lab',
      descricao: 'Chave pública do realm e URLs da conta. Público (é o que o badge consulta).',
    },
    {
      endpoint: 'GET /admin/serverinfo',
      cli: 'kcadm.sh get serverinfo',
      descricao: 'Versão, provedores e temas instalados. Exige token de admin.',
    },
    {
      endpoint: 'GET /admin/realms/lab',
      cli: 'kcadm.sh get realms/lab',
      descricao: 'Configuração completa do realm: tokens, sessões, força bruta, SMTP.',
    },
    {
      endpoint: 'POST /realms/master/protocol/openid-connect/token',
      cli: 'kcadm.sh config credentials --realm master --user admin',
      descricao: 'Token de admin (client admin-cli) que o backend usa na Admin API.',
    },
  ];

  constructor() {
    this.carregar();
    this.api
      .credenciais()
      .subscribe({ next: (r) => this.credenciais.set(r.dados), error: () => undefined });
  }

  protected carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.status().subscribe({
      next: (r) => {
        this.status.set(r.dados);
        this.carregando.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.carregando.set(false);
      },
    });
  }

  protected async preparar(): Promise<void> {
    await this.executar('Preparar', () => firstValueFrom(this.api.preparar()));
  }

  protected async recriar(): Promise<void> {
    if (!this.confirmandoRecriar()) {
      this.confirmandoRecriar.set(true);
      return;
    }
    this.confirmandoRecriar.set(false);
    await this.executar('Recriar do zero', () => firstValueFrom(this.api.recriar()));
  }

  private async executar(
    titulo: string,
    acao: () => Promise<{ dados: Preparacao }>,
  ): Promise<void> {
    this.ocupado.set(true);
    this.erro.set(null);
    this.preparacao.set(null);
    try {
      const r = await acao();
      this.preparacao.set({ titulo, dados: r.dados });
      this.carregar();
      this.servidor.verificar();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.ocupado.set(false);
    }
  }
}
