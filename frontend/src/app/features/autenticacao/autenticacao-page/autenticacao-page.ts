import { KeyValuePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  AcaoRequerida,
  Email,
  EmailResumo,
  EnvioEmail,
  FluxoStepUp,
  ForcaBruta,
  SegurancaUsuario,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { AutenticacaoApi } from '../autenticacao-api';

const USUARIOS_LAB = ['ana', 'bruno', 'carla', 'diego', 'elisa'];

const VALIDADES = [
  { segundos: 300, rotulo: '5 minutos' },
  { segundos: 600, rotulo: '10 minutos' },
  { segundos: 3600, rotulo: '1 hora' },
  { segundos: 43200, rotulo: '12 horas' },
];

@Component({
  selector: 'app-autenticacao-page',
  imports: [PaginaCabecalho, TabelaEndpoints, RouterLink, KeyValuePipe],
  templateUrl: './autenticacao-page.html',
  styleUrl: './autenticacao-page.scss',
  host: { class: 'pagina', 'data-tipo': 'mfa' },
})
export class AutenticacaoPage {
  private readonly api = inject(AutenticacaoApi);

  protected readonly usuariosLab = USUARIOS_LAB;
  protected readonly validades = VALIDADES;
  protected readonly formatarData = formatarData;

  protected readonly acoes = signal<AcaoRequerida[]>([]);
  protected readonly acoesHabilitadas = computed(() => this.acoes().filter((a) => a.habilitada));

  // ---------- E-mail de ações ----------
  protected readonly usuarioEmail = signal('carla');
  protected readonly acoesEmail = signal<string[]>(['UPDATE_PASSWORD']);
  protected readonly validade = signal(600);
  protected readonly envio = signal<EnvioEmail | null>(null);

  // ---------- Caixa do Mailpit ----------
  protected readonly emails = signal<EmailResumo[] | null>(null);
  protected readonly emailAberto = signal<Email | null>(null);

  // ---------- Segurança do usuário ----------
  protected readonly usuarioSeguranca = signal('carla');
  protected readonly seguranca = signal<SegurancaUsuario | null>(null);
  protected readonly acoesPendentes = signal<string[]>([]);

  // ---------- Força bruta ----------
  protected readonly usuarioBloqueio = signal('carla');
  protected readonly forcaBruta = signal<ForcaBruta | null>(null);

  protected readonly stepUp = signal<FluxoStepUp | null>(null);

  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'PUT /admin/realms/lab/users/{id}/execute-actions-email',
      cli: 'kcadm.sh update users/{id}/execute-actions-email -r lab -b \'["UPDATE_PASSWORD"]\'',
      descricao: 'Envia um e-mail com link (action token) para a pessoa cumprir as ações.',
    },
    {
      endpoint: 'GET /api/v1/messages (Mailpit)',
      cli: 'curl -s http://localhost:28025/api/v1/messages',
      descricao: 'O Mailpit captura todo e-mail do lab; o backend lê a mensagem pela API dele.',
    },
    {
      endpoint: 'GET …/attack-detection/brute-force/users/{id}',
      cli: 'kcadm.sh get attack-detection/brute-force/users/{id} -r lab',
      descricao: 'Falhas de login, último IP e se o usuário está bloqueado.',
    },
    {
      endpoint: 'DELETE …/attack-detection/brute-force/users/{id}',
      cli: 'kcadm.sh delete attack-detection/brute-force/users/{id} -r lab',
      descricao: 'Desbloqueia antes do tempo.',
    },
    {
      endpoint: 'PUT …/authentication/required-actions/{alias}',
      cli: 'kcadm.sh update authentication/required-actions/CONFIGURE_TOTP -r lab -s enabled=true',
      descricao: 'Liga/desliga uma required action ou a torna padrão para novos usuários.',
    },
    {
      endpoint: 'GET …/authentication/flows/{alias}/executions',
      cli: 'kcadm.sh get authentication/flows/lab-navegador-step-up/executions -r lab',
      descricao: 'Os passos do fluxo de autenticação (o de step-up, aqui).',
    },
  ];

  constructor() {
    this.api.acoesRequeridas().subscribe({
      next: (r) => this.acoes.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.api.stepUp().subscribe({ next: (r) => this.stepUp.set(r.dados), error: () => undefined });
    this.carregarEmails();
    this.consultarBloqueio();
    this.carregarSeguranca();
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
    return (evento.target as HTMLInputElement | HTMLSelectElement).value.trim();
  }

  protected alternar(lista: 'email' | 'pendentes', alias: string, evento: Event): void {
    const marcado = (evento.target as HTMLInputElement).checked;
    const alvo = lista === 'email' ? this.acoesEmail : this.acoesPendentes;
    alvo.update((atual) =>
      marcado ? [...new Set([...atual, alias])] : atual.filter((a) => a !== alias),
    );
  }

  // ---------- E-mail de ações ----------
  protected enviar(): void {
    if (!this.acoesEmail().length) {
      this.erro.set('Escolha ao menos uma ação.');
      return;
    }
    void this.executar(async () => {
      const r = await firstValueFrom(
        this.api.enviarAcoes(this.usuarioEmail(), this.acoesEmail(), this.validade()),
      );
      this.envio.set(r.dados);
      this.carregarEmails();
    });
  }

  // ---------- Caixa ----------
  protected carregarEmails(): void {
    this.api.emails().subscribe({
      next: (r) => this.emails.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  protected abrirEmail(id: string): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.email(id));
      this.emailAberto.set(r.dados);
    });
  }

  protected limparEmails(): void {
    void this.executar(async () => {
      await firstValueFrom(this.api.limparEmails());
      this.emails.set([]);
      this.emailAberto.set(null);
      this.aviso.set('Caixa do Mailpit esvaziada.');
    });
  }

  // ---------- Segurança ----------
  protected carregarSeguranca(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.seguranca(this.usuarioSeguranca()));
      this.seguranca.set(r.dados);
      this.acoesPendentes.set(r.dados.acoesRequeridas);
    });
  }

  protected salvarPendentes(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(
        this.api.definirAcoes(this.usuarioSeguranca(), this.acoesPendentes()),
      );
      this.seguranca.set(r.dados);
      this.acoesPendentes.set(r.dados.acoesRequeridas);
      this.aviso.set(
        r.dados.acoesRequeridas.length
          ? `No próximo login, ${r.dados.usuario} vai cumprir: ${r.dados.acoesRequeridas.join(', ')}.`
          : `${r.dados.usuario} não tem ações pendentes.`,
      );
    });
  }

  protected removerCredencial(id: string, tipo: string): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.removerCredencial(this.usuarioSeguranca(), id));
      this.seguranca.set(r.dados);
      this.aviso.set(`Credencial ${tipo} removida.`);
    });
  }

  // ---------- Força bruta ----------
  protected consultarBloqueio(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.forcaBruta(this.usuarioBloqueio()));
      this.forcaBruta.set(r.dados);
    });
  }

  protected desbloquear(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.desbloquear(this.usuarioBloqueio()));
      this.forcaBruta.set(r.dados);
      this.aviso.set(`${r.dados.usuario} desbloqueado e contador de falhas zerado.`);
    });
  }

  // ---------- Required actions ----------
  protected configurar(acao: AcaoRequerida, campo: 'habilitada' | 'padrao', evento: Event): void {
    const marcado = (evento.target as HTMLInputElement).checked;
    const habilitada = campo === 'habilitada' ? marcado : acao.habilitada;
    const padrao = campo === 'padrao' ? marcado : acao.padrao;
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.configurarAcao(acao.alias, habilitada, padrao));
      this.acoes.update((lista) => lista.map((a) => (a.alias === r.dados.alias ? r.dados : a)));
    });
  }
}
