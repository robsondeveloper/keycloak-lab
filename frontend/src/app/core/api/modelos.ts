/**
 * Tipos do contrato da API (docs/API.md). Os nomes dos campos seguem exatamente o backend.
 */

// ---------- Envelope ----------

export type AlvoChamada = 'KEYCLOAK' | 'LDAP' | 'LLDAP' | 'MAILPIT' | 'API' | 'NAVEGADOR';

/**
 * Uma chamada feita pelo backend: HTTP ao Keycloak, operação LDAP, GraphQL ao LLDAP, consulta ao
 * Mailpit, chamada à própria API protegida ou um redirecionamento seguido pelo navegador.
 */
export interface Chamada {
  alvo: AlvoChamada;
  /** Equivalente na linha de comando (curl, kcadm.sh, ldapsearch) ou a URL aberta no navegador. */
  cli: string;
  /** GET POST PUT DELETE | BIND SEARCH EXOP (LDAP) | EVENTO (backchannel) */
  metodo: string;
  /** Path + query no servidor, ou DN base + filtro no LDAP. */
  caminho: string;
  /** Status HTTP, código de resultado LDAP (0, 32, 49…) ou null. */
  status: number | null;
  duracaoMs: number;
  identidade: string | null;
  cabecalhos: string[];
  corpo: string | null;
  resposta: string | null;
  erro: string | null;
}

/** Envelope didático: o payload + cada chamada feita pelo backend + o tempo total. */
export interface Resultado<T> {
  dados: T;
  chamadas: Chamada[];
  duracaoMs: number;
}

export interface ErroApi {
  status: number;
  mensagem: string;
  chamadas?: Chamada[];
}

export interface Remocao {
  nome: string;
  removido: boolean;
}

/** Resposta do token endpoint. Os tokens vêm inteiros em `dados` (exceção didática). */
export interface Tokens {
  accessToken: string | null;
  idToken: string | null;
  refreshToken: string | null;
  tipo: string | null;
  expiraEmSegundos: number | null;
  refreshExpiraEmSegundos: number | null;
  escopo: string | null;
}

export type Claims = Record<string, unknown>;

// ---------- Sistema ----------
export type EstadoSaude = 'ATIVO' | 'DEGRADADO' | 'INDISPONIVEL';

export interface Saude {
  estado: EstadoSaude;
  versao: string | null;
  latenciaMs: number;
  detalhe: string;
}

export interface Discovery {
  issuer: string;
  authorizationEndpoint: string;
  tokenEndpoint: string;
  jwksUri: string;
  userinfoEndpoint: string;
  introspectionEndpoint: string;
  revocationEndpoint: string;
  endSessionEndpoint: string;
  deviceAuthorizationEndpoint: string;
  grantTypes: string[];
  codeChallengeMethods: string[];
  escopos: string[];
  documento: Claims;
}

export interface RealmResumo {
  nome: string;
  nomeExibicao: string | null;
  loginComEmail: boolean;
  registro: boolean;
  forcaBruta: boolean;
  falhasMaximas: number;
  politicaSenha: string | null;
  eventosLogin: boolean;
  eventosAdmin: boolean;
  sslExigido: string;
  accessTokenSegundos: number;
  sessaoOciosaSegundos: number;
  remetenteEmail: string | null;
}

export interface Contagens {
  clients: number;
  usuarios: number;
  grupos: number;
}

export interface Dependencia {
  nome: string;
  estado: EstadoSaude;
  detalhe: string;
}

export interface Status {
  versao: string | null;
  discovery: Discovery | null;
  realm: RealmResumo | null;
  contagens: Contagens | null;
  dependencias: Dependencia[];
}

export type SituacaoPasso = 'CRIADO' | 'JA_EXISTIA' | 'ATUALIZADO';

export interface PassoPreparacao {
  descricao: string;
  situacao: SituacaoPasso;
}

export interface Preparacao {
  passos: PassoPreparacao[];
}

export interface Endereco {
  nome: string;
  url: string;
}

export interface UsuarioCredencial {
  usuario: string;
  senha: string;
  origem: 'LOCAL' | 'LDAP' | string;
  grupo: string | null;
}

export interface ClienteCredencial {
  clientId: string;
  tipo: string;
  segredo: string | null;
}

export interface Credenciais {
  enderecos: Endereco[];
  usuarios: UsuarioCredencial[];
  clients: ClienteCredencial[];
  admin: { usuario: string; senha: string };
  comandos: string[];
}

// ---------- Clients ----------
export interface Cliente {
  id: string;
  clientId: string;
  nome: string | null;
  descricao: string | null;
  publico: boolean;
  fluxoPadrao: boolean;
  fluxoDireto: boolean;
  contasServico: boolean;
  dispositivo: boolean;
  tokenExchange: boolean;
  pkce: string | null;
  redirectUris: string[];
  webOrigins: string[];
  postLogoutRedirectUris: string[];
  backchannelLogoutUrl: string | null;
  /** null em GET /v1/clients: só o detalhe (GET /v1/clients/{clientId}) busca os escopos. */
  escoposPadrao: string[] | null;
  escoposOpcionais: string[] | null;
}

export interface Segredo {
  clientId: string;
  segredo: string;
  igualAoDoLab: boolean;
}

// ---------- Fluxos ----------
export type ClienteInterativo = 'lab-spa' | 'lab-bff';
export type NivelAcr = 'senha' | 'mfa';
export type PromptOidc = 'login' | 'consent';

export interface IniciarFluxo {
  client: ClienteInterativo;
  escopo: string;
  acr: NivelAcr | null;
  prompt: PromptOidc | null;
}

export interface InicioFluxo {
  state: string;
  client: ClienteInterativo;
  urlAutorizacao: string;
  redirectUri: string;
  codeVerifier: string;
  codeChallenge: string;
  metodoDesafio: string;
  nonce: string;
}

export type SituacaoFluxo = 'AGUARDANDO' | 'CONCLUIDO' | 'ERRO';

export interface ResultadoFluxo {
  state: string;
  client: ClienteInterativo;
  situacao: SituacaoFluxo;
  tentativas: number;
  erro: string | null;
  usuario: string | null;
  tokens: Tokens | null;
  claimsAccess: Claims | null;
  claimsId: Claims | null;
}

// ---------- Tokens ----------
export interface PartesToken {
  cabecalho: string;
  payload: string;
  assinatura: string;
}

export interface ChaveJwks {
  kid: string;
  kty: string;
  alg: string | null;
  use: string | null;
  modulo: string | null;
}

export interface AnatomiaToken {
  cabecalho: Claims;
  payload: Claims;
  partes: PartesToken;
  algoritmo: string | null;
  kid: string | null;
  tipo: string | null;
  assinaturaValida: boolean;
  motivo: string;
  chave: ChaveJwks | null;
  emitidoEm: string | null;
  expiraEm: string | null;
  segundosRestantes: number | null;
}

export interface Introspeccao {
  ativo: boolean;
  resposta: Claims;
}

export interface RespostaHttp {
  status: number;
  corpo: unknown;
}

export interface TokensRenovados {
  tokens: Tokens;
  claimsAccess: Claims | null;
  claimsAnteriores: Claims | null;
}

export type TipoTokenRevogado = 'access_token' | 'refresh_token';

/** Clients que recebem refresh token de uma pessoa: podem renovar e revogar. */
export type ClienteComRefresh = ClienteInterativo | 'lab-dispositivo';

export interface Revogacao {
  revogado: boolean;
  tipo: string;
}

export interface UrlNavegador {
  url: string;
}

// ---------- Serviços ----------
export interface TokenServico {
  accessToken: string;
  expiraEmSegundos: number | null;
  audiencia: string[];
  emitidoPara: string | null;
  papeisRealm: string[];
  papeisApi: string[];
  claims: Claims;
}

export type RecursoProtegido = 'eu' | 'pedidos' | 'relatorios';

export interface ChamadaApi {
  metodo: string;
  recurso: RecursoProtegido;
  status: number;
  corpo: unknown;
  wwwAuthenticate: string | null;
}

export interface Audiencia {
  ligada: boolean;
  scope: string;
  mapper: string;
}

export interface TokenTrocado {
  accessToken: string;
  audiencia: string[];
  emitidoPara: string | null;
  claims: Claims;
  tipoEmitido: string | null;
}

// ---------- Dispositivo ----------
export interface InicioDispositivo {
  id: string;
  userCode: string;
  verificationUri: string;
  verificationUriComplete: string;
  expiraEmSegundos: number;
  intervaloSegundos: number;
}

export type SituacaoDispositivo = 'PENDENTE' | 'DEVAGAR' | 'CONCLUIDO' | 'EXPIRADO' | 'NEGADO';

export interface ConsultaDispositivo {
  situacao: SituacaoDispositivo;
  erro: string | null;
  descricao: string | null;
  tentativas: number;
  intervaloSegundos: number;
  usuario: string | null;
  tokens: Tokens | null;
  claimsAccess: Claims | null;
}

// ---------- Usuários ----------
export type OrigemUsuario = 'LOCAL' | 'LDAP';

export interface Usuario {
  id: string;
  usuario: string;
  email: string | null;
  emailVerificado: boolean;
  ativo: boolean;
  nome: string | null;
  origem: OrigemUsuario;
  federacao: string | null;
  grupos: string[];
  papeisRealm: string[];
  atributos: Record<string, string[]>;
  acoesRequeridas: string[];
}

export interface NovoUsuario {
  usuario: string;
  email: string;
  senha: string;
  grupo: string | null;
}

export interface Grupo {
  id: string;
  nome: string;
  caminho: string;
  papeisRealm: string[];
}

export interface Papel {
  nome: string;
  descricao: string | null;
  composto: boolean;
  compostos: string[];
}

export interface TokenExemplo {
  usuario: string;
  client: string;
  papeisRealm: string[];
  papeisApi: string[];
  audiencia: string[];
  departamento: string | null;
  claims: Claims;
}

export interface MapperDepartamento {
  ligado: boolean;
  scope: string;
  claim: string;
}

// ---------- Federação ----------
export interface MapperLdap {
  nome: string;
  tipo: string;
}

export interface ProvedorLdap {
  id: string;
  nome: string;
  fornecedor: string;
  url: string;
  usersDn: string;
  bindDn: string;
  filtroUsuarios: string | null;
  modoEdicao: string;
  importar: boolean;
  mappers: MapperLdap[];
}

export interface EntradaLdap {
  dn: string;
  uid: string;
  nome: string | null;
  email: string | null;
  grupos: string[];
}

export interface UsuarioImportado {
  usuario: string;
  id: string;
  federacao: string | null;
  criadoEm: string | null;
}

export interface UsuariosFederados {
  noKeycloak: UsuarioImportado[];
  soNoLdap: string[];
}

export type TipoSincronizacao = 'COMPLETA' | 'ALTERADOS';

export interface Sincronizacao {
  tipo: TipoSincronizacao;
  adicionados: number;
  atualizados: number;
  removidos: number;
  falhas: number;
  status: string | null;
}

// ---------- Autenticação forte ----------
export interface EmailResumo {
  id: string;
  de: string;
  para: string[];
  assunto: string;
  criadoEm: string;
  trecho: string;
}

export interface Email extends EmailResumo {
  texto: string;
  links: string[];
}

export interface EnvioEmail {
  usuario: string;
  email: string;
  acoes: string[];
  mensagem: EmailResumo | null;
  link: string | null;
}

export interface ForcaBruta {
  usuario: string;
  bloqueado: boolean;
  falhas: number;
  ultimaFalha: string | null;
  ultimoIp: string | null;
}

export interface AcaoRequerida {
  alias: string;
  nome: string;
  habilitada: boolean;
  padrao: boolean;
  prioridade: number;
}

export interface Credencial {
  id: string;
  tipo: string;
  rotulo: string | null;
  criadaEm: string | null;
}

export interface SegurancaUsuario {
  usuario: string;
  id: string;
  acoesRequeridas: string[];
  credenciais: Credencial[];
}

export interface Execucao {
  nivel: number;
  nome: string;
  provedor: string | null;
  requisito: string;
}

export interface FluxoStepUp {
  alias: string;
  usadoPor: string[];
  mapaAcr: Record<string, number>;
  execucoes: Execucao[];
}

// ---------- Sessões e eventos ----------
export interface EventoLogin {
  hora: string;
  tipo: string;
  usuario: string | null;
  client: string | null;
  ip: string | null;
  sessao: string | null;
  erro: string | null;
  detalhes: Record<string, string>;
}

export interface EventoAdmin {
  hora: string;
  operacao: string;
  recurso: string;
  caminho: string;
  autor: string | null;
  ip: string | null;
  representacao: string | null;
  erro: string | null;
}

export interface Sessao {
  id: string;
  usuario: string;
  ip: string | null;
  inicio: string;
  ultimoAcesso: string;
  clients: string[];
}

export interface LogoutRecebido {
  id: number;
  recebidoEm: string;
  sid: string | null;
  sub: string | null;
  usuario: string | null;
  issuer: string | null;
  audiencia: string[];
  eventos: Claims | null;
  assinaturaValida: boolean;
  valido: boolean;
  motivo: string;
  kid: string | null;
  cabecalho: Claims | null;
  payload: Claims | null;
  chamada: Chamada | null;
}

// ---------- Console ----------
export type MetodoConsole = 'GET' | 'POST' | 'PUT' | 'DELETE';
export type FormatoConsole = 'JSON' | 'FORM';

export interface ConsoleRequest {
  metodo: MetodoConsole;
  caminho: string;
  corpo: string | null;
  formato: FormatoConsole;
  token: string | null;
}

export interface ConsoleResposta {
  status: number;
  resposta: unknown;
  erro: string | null;
}
