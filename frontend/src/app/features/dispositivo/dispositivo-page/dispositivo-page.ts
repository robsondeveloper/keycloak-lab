import { DatePipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  ConsultaDispositivo,
  InicioDispositivo,
  SituacaoDispositivo,
} from '../../../core/api/modelos';
import { TokensLab } from '../../../core/tokens/tokens-lab';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarSegundos } from '../../../core/util/formatos';
import { criarRelogio, ttlRestante } from '../../../core/util/relogio';
import { BotaoCopiar } from '../../../shared/ui/botao-copiar/botao-copiar';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { TabelaClaims } from '../../../shared/ui/tabela-claims/tabela-claims';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { VisorJwt } from '../../../shared/ui/visor-jwt/visor-jwt';
import { DispositivoApi } from '../dispositivo-api';

interface RegistroConsulta {
  hora: Date;
  consulta: ConsultaDispositivo;
}

const FINAIS: readonly SituacaoDispositivo[] = ['CONCLUIDO', 'EXPIRADO', 'NEGADO'];

@Component({
  selector: 'app-dispositivo-page',
  imports: [
    PaginaCabecalho,
    TabelaEndpoints,
    TabelaClaims,
    VisorJwt,
    BotaoCopiar,
    DatePipe,
    RouterLink,
  ],
  templateUrl: './dispositivo-page.html',
  styleUrl: './dispositivo-page.scss',
  host: { class: 'pagina', 'data-tipo': 'oidc' },
})
export class DispositivoPage {
  private readonly api = inject(DispositivoApi);
  private readonly tokensLab = inject(TokensLab);
  private readonly router = inject(Router);
  private readonly agora = criarRelogio();

  protected readonly inicio = signal<InicioDispositivo | null>(null);
  private readonly recebidoEm = signal(0);
  protected readonly consultas = signal<RegistroConsulta[]>([]);
  protected readonly ultima = computed(() => this.consultas().at(-1)?.consulta ?? null);
  protected readonly automatico = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly ocupado = signal(false);
  private timer: ReturnType<typeof setTimeout> | undefined;

  protected readonly restante = computed(() => {
    const i = this.inicio();
    return i ? ttlRestante(i.expiraEmSegundos, this.recebidoEm(), this.agora()) : 0;
  });
  protected readonly restanteTexto = computed(() => formatarSegundos(this.restante()));
  protected readonly intervalo = computed(
    () => this.ultima()?.intervaloSegundos ?? this.inicio()?.intervaloSegundos ?? 5,
  );
  protected readonly terminou = computed(() => {
    const u = this.ultima();
    return !!u && FINAIS.includes(u.situacao);
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'POST …/openid-connect/auth/device',
      cli: 'curl -d client_id=lab-dispositivo -d scope="openid profile" http://localhost:28400/realms/lab/protocol/openid-connect/auth/device',
      descricao:
        'Devolve device_code (secreto, fica no aparelho), user_code (curto, para a pessoa) e a URL de verificação.',
    },
    {
      endpoint: 'GET /realms/lab/device',
      cli: 'http://localhost:28400/realms/lab/device?user_code=WDJB-MJHT',
      descricao: 'Aberta pela pessoa em outro aparelho: digita o código, faz login e aprova.',
    },
    {
      endpoint: 'POST …/openid-connect/token (device_code)',
      cli: 'curl -d grant_type=urn:ietf:params:oauth:grant-type:device_code -d device_code=… -d client_id=lab-dispositivo …/token',
      descricao:
        'Polling: authorization_pending, slow_down, expired_token, access_denied ou os tokens.',
    },
  ];

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.timer));
  }

  protected iniciar(): void {
    this.pararAutomatico();
    this.erro.set(null);
    this.ocupado.set(true);
    this.api.iniciar('openid profile').subscribe({
      next: (r) => {
        this.inicio.set(r.dados);
        this.recebidoEm.set(Date.now());
        this.consultas.set([]);
        this.ocupado.set(false);
      },
      error: (e) => {
        this.erro.set(mensagemDeErro(e));
        this.ocupado.set(false);
      },
    });
  }

  private async consultarUmaVez(): Promise<ConsultaDispositivo | null> {
    const id = this.inicio()?.id;
    if (!id) return null;
    try {
      const r = await firstValueFrom(this.api.consultar(id));
      this.consultas.update((lista) => [...lista, { hora: new Date(), consulta: r.dados }]);
      if (r.dados.situacao === 'CONCLUIDO' && r.dados.tokens) {
        this.tokensLab.guardar({
          origem: 'Device grant (lab-dispositivo)',
          client: 'lab-dispositivo',
          usuario: r.dados.usuario,
          tokens: r.dados.tokens,
        });
      }
      return r.dados;
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
      this.pararAutomatico();
      return null;
    }
  }

  protected async consultar(): Promise<void> {
    this.erro.set(null);
    this.ocupado.set(true);
    await this.consultarUmaVez();
    this.ocupado.set(false);
  }

  /** Duas consultas sem respeitar o intervalo: a segunda volta slow_down. */
  protected async consultarRapido(): Promise<void> {
    this.erro.set(null);
    this.ocupado.set(true);
    const primeira = await this.consultarUmaVez();
    if (primeira && !FINAIS.includes(primeira.situacao)) await this.consultarUmaVez();
    this.ocupado.set(false);
  }

  protected alternarAutomatico(): void {
    if (this.automatico()) {
      this.pararAutomatico();
      return;
    }
    this.automatico.set(true);
    this.agendar();
  }

  private agendar(): void {
    clearTimeout(this.timer);
    this.timer = setTimeout(async () => {
      if (!this.automatico()) return;
      const r = await this.consultarUmaVez();
      if (!r || FINAIS.includes(r.situacao) || this.restante() === 0) {
        this.pararAutomatico();
        return;
      }
      this.agendar();
    }, this.intervalo() * 1000);
  }

  private pararAutomatico(): void {
    this.automatico.set(false);
    clearTimeout(this.timer);
  }

  protected analisar(): void {
    void this.router.navigate(['/tokens']);
  }
}
