/** Tipo visual de um módulo — corresponde à área do Keycloak que ele explora. */
export type TipoModulo =
  | 'sistema'
  | 'realm'
  | 'oidc'
  | 'token'
  | 'servico'
  | 'usuario'
  | 'ldap'
  | 'mfa'
  | 'evento'
  | 'api';

export type GrupoModulo =
  'Fundamentos' | 'Fluxos OAuth 2.0 e OIDC' | 'Identidade' | 'Operação e ferramentas';

export interface ModuloLab {
  /** Rota do Angular ('' = início). */
  rota: string;
  titulo: string;
  tipo: TipoModulo;
  /** Endpoint (ou área) do Keycloak que o módulo mais usa — aparece na navegação. */
  caminho: string;
  /** O que o aluno aprende ali, em uma frase. */
  aprende: string;
  grupo: GrupoModulo;
}

export const ROTULO_TIPO: Record<TipoModulo, string> = {
  sistema: 'SISTEMA',
  realm: 'REALM',
  oidc: 'OIDC',
  token: 'TOKEN',
  servico: 'SERVIÇO',
  usuario: 'USUÁRIO',
  ldap: 'LDAP',
  mfa: 'MFA',
  evento: 'EVENTO',
  api: 'API',
};

export const GRUPOS: readonly GrupoModulo[] = [
  'Fundamentos',
  'Fluxos OAuth 2.0 e OIDC',
  'Identidade',
  'Operação e ferramentas',
];

export const MODULOS: readonly ModuloLab[] = [
  {
    rota: '',
    titulo: 'Início e visão geral',
    tipo: 'sistema',
    caminho: '.well-known/openid-configuration',
    aprende: 'Estado do Keycloak, o realm lab e o discovery document de onde sai todo o resto.',
    grupo: 'Fundamentos',
  },
  {
    rota: 'clients',
    titulo: 'Realms e clients',
    tipo: 'realm',
    caminho: 'admin/realms/lab/clients',
    aprende: 'Client público × confidencial, fluxos ligados, redirect URIs e rotação de segredo.',
    grupo: 'Fundamentos',
  },
  {
    rota: 'fluxo-codigo',
    titulo: 'Authorization Code + PKCE',
    tipo: 'oidc',
    caminho: 'openid-connect/auth',
    aprende: 'Login de uma pessoa na tela real do Keycloak, com state, nonce e code_verifier.',
    grupo: 'Fluxos OAuth 2.0 e OIDC',
  },
  {
    rota: 'tokens',
    titulo: 'Anatomia dos tokens',
    tipo: 'token',
    caminho: 'openid-connect/certs',
    aprende:
      'Access, ID e refresh token: assinatura pela JWKS, introspecção, renovação e revogação.',
    grupo: 'Fluxos OAuth 2.0 e OIDC',
  },
  {
    rota: 'servicos',
    titulo: 'Serviço a serviço',
    tipo: 'servico',
    caminho: 'grant_type=client_credentials',
    aprende: 'Client credentials, a API protegida respondendo 401 × 403 e o token exchange.',
    grupo: 'Fluxos OAuth 2.0 e OIDC',
  },
  {
    rota: 'dispositivo',
    titulo: 'Device Authorization Grant',
    tipo: 'oidc',
    caminho: 'openid-connect/auth/device',
    aprende: 'Login de uma "TV" sem teclado: código curto, outra aba e polling do token.',
    grupo: 'Fluxos OAuth 2.0 e OIDC',
  },
  {
    rota: 'usuarios',
    titulo: 'Usuários, grupos e papéis',
    tipo: 'usuario',
    caminho: 'admin/realms/lab/users',
    aprende: 'Grupos, papéis compostos e mappers mudam o token — mas só no próximo emitido.',
    grupo: 'Identidade',
  },
  {
    rota: 'federacao',
    titulo: 'Federação LDAP',
    tipo: 'ldap',
    caminho: 'ou=people,dc=lab,dc=local',
    aprende:
      'Usuários que vivem no diretório (lldap) e logam pelo Keycloak, que só confere a senha.',
    grupo: 'Identidade',
  },
  {
    rota: 'autenticacao',
    titulo: 'Autenticação forte',
    tipo: 'mfa',
    caminho: 'execute-actions-email',
    aprende: 'Required actions por e-mail, OTP, passkeys, proteção contra força bruta e step-up.',
    grupo: 'Identidade',
  },
  {
    rota: 'eventos',
    titulo: 'Sessões e eventos',
    tipo: 'evento',
    caminho: 'admin/realms/lab/events',
    aprende: 'Quem logou, o que o admin mudou, derrubar sessões e receber o backchannel logout.',
    grupo: 'Operação e ferramentas',
  },
  {
    rota: 'console',
    titulo: 'Console da Admin API',
    tipo: 'api',
    caminho: '/admin/realms/lab/*',
    aprende:
      'Qualquer chamada à Admin API ou aos endpoints de protocolo — o console nativo é só um cliente.',
    grupo: 'Operação e ferramentas',
  },
];
