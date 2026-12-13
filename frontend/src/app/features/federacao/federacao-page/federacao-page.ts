import { Component, computed, inject, signal } from '@angular/core';
import { FormField, form, pattern, required, submit } from '@angular/forms/signals';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import {
  EntradaLdap,
  ProvedorLdap,
  Sincronizacao,
  TipoSincronizacao,
  UsuariosFederados,
} from '../../../core/api/modelos';
import { mensagemDeErro } from '../../../core/util/erros';
import { formatarData } from '../../../core/util/formatos';
import { PaginaCabecalho } from '../../../shared/ui/pagina-cabecalho/pagina-cabecalho';
import { EndpointDoc, TabelaEndpoints } from '../../../shared/ui/tabela-endpoints/tabela-endpoints';
import { FederacaoApi } from '../federacao-api';

@Component({
  selector: 'app-federacao-page',
  imports: [PaginaCabecalho, TabelaEndpoints, FormField, RouterLink],
  templateUrl: './federacao-page.html',
  styleUrl: './federacao-page.scss',
  host: { class: 'pagina', 'data-tipo': 'ldap' },
})
export class FederacaoPage {
  private readonly api = inject(FederacaoApi);

  protected readonly formatarData = formatarData;
  protected readonly provedor = signal<ProvedorLdap | null>(null);
  protected readonly entradas = signal<EntradaLdap[] | null>(null);
  protected readonly federados = signal<UsuariosFederados | null>(null);
  protected readonly sincronizacao = signal<Sincronizacao | null>(null);
  protected readonly uid = signal('diego');

  protected readonly erro = signal<string | null>(null);
  protected readonly aviso = signal<string | null>(null);
  protected readonly ocupado = signal(false);

  /** uid → está no banco do Keycloak? Para marcar a lista do LDAP. */
  protected readonly importados = computed(
    () => new Set((this.federados()?.noKeycloak ?? []).map((u) => u.usuario)),
  );

  protected readonly senha = signal({ usuario: 'diego', novaSenha: 'outra-senha-123' });
  protected readonly senhaForm = form(this.senha, (s) => {
    required(s.usuario, { message: 'Informe o usuário' });
    pattern(s.usuario, /^[a-z0-9][a-z0-9._-]{1,39}$/, { message: 'Usuário inválido' });
    required(s.novaSenha, { message: 'Informe a nova senha' });
  });

  protected readonly endpoints: EndpointDoc[] = [
    {
      endpoint: 'LDAP BIND + SEARCH',
      cli: 'ldapsearch -H ldap://localhost:23890 -D "uid=admin,ou=people,dc=lab,dc=local" -W -b "ou=people,dc=lab,dc=local" "(uid=diego)"',
      descricao: 'Lido direto no diretório (lldap), sem passar pelo Keycloak.',
    },
    {
      endpoint: 'GET /admin/realms/lab/components?type=…UserStorageProvider',
      cli: 'kcadm.sh get components -r lab -q type=org.keycloak.storage.UserStorageProvider',
      descricao: 'A configuração da federação: URL, DNs, filtro, modo de edição.',
    },
    {
      endpoint: 'GET /admin/realms/lab/users/count?username=diego',
      cli: 'kcadm.sh get users/count -r lab -q username=diego',
      descricao: 'Conta só o banco local: a única leitura que não importa do LDAP.',
    },
    {
      endpoint: 'POST …/user-storage/{id}/sync?action=triggerFullSync',
      cli: 'kcadm.sh create user-storage/{id}/sync?action=triggerFullSync -r lab',
      descricao: 'Importa (ou atualiza) todos os usuários do diretório.',
    },
    {
      endpoint: 'PUT …/users/{id}/reset-password',
      cli: 'kcadm.sh set-password -r lab --username diego --new-password …',
      descricao: 'Em READ_ONLY o Keycloak recusa: a senha é do diretório.',
    },
  ];

  constructor() {
    this.api.provedor().subscribe({
      next: (r) => this.provedor.set(r.dados),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.buscarLdap();
    this.carregarFederados();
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

  protected editarUid(evento: Event): void {
    this.uid.set((evento.target as HTMLInputElement).value.trim());
  }

  protected buscarLdap(evento?: Event): void {
    evento?.preventDefault();
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.ldap(this.uid()));
      this.entradas.set(r.dados);
    });
  }

  protected carregarFederados(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.usuarios());
      this.federados.set(r.dados);
    });
  }

  protected sincronizar(tipo: TipoSincronizacao): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.sincronizar(tipo));
      this.sincronizacao.set(r.dados);
      const f = await firstValueFrom(this.api.usuarios());
      this.federados.set(f.dados);
    });
  }

  protected removerImportados(): void {
    void this.executar(async () => {
      const r = await firstValueFrom(this.api.removerImportados());
      const removidos = r.dados.filter((x) => x.removido).map((x) => x.nome);
      this.sincronizacao.set(null);
      const f = await firstValueFrom(this.api.usuarios());
      this.federados.set(f.dados);
      this.aviso.set(
        removidos.length
          ? `Cópias locais apagadas: ${removidos.join(', ')}. O diretório não mudou.`
          : 'Nenhuma cópia local para apagar.',
      );
    });
  }

  protected trocarSenha(evento: Event): void {
    evento.preventDefault();
    submit(this.senhaForm, async () => {
      const { usuario, novaSenha } = this.senha();
      this.erro.set(null);
      this.aviso.set(null);
      this.ocupado.set(true);
      try {
        await firstValueFrom(this.api.senha(usuario, novaSenha));
        this.aviso.set(`Senha de ${usuario} trocada pelo Keycloak (o modo de edição permite).`);
      } catch (e) {
        this.aviso.set(`Recusado, como esperado em READ_ONLY: ${mensagemDeErro(e)}`);
      } finally {
        this.ocupado.set(false);
      }
      return undefined;
    });
  }
}
