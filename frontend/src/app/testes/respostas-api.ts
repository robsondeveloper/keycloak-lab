// Gerado a partir de respostas reais do backend (lab no ar), com as listas encurtadas e os JWT
// trocados por tokens sintéticos (mesmas claims, assinatura falsa). Tipado com o contrato de
// modelos.ts: se o backend e o contrato divergirem, o teste de acessibilidade nem compila.
import {
  AcaoRequerida,
  AnatomiaToken,
  Audiencia,
  Chamada,
  Cliente,
  Credenciais,
  EmailResumo,
  EntradaLdap,
  EventoAdmin,
  EventoLogin,
  FluxoStepUp,
  ForcaBruta,
  Grupo,
  LogoutRecebido,
  MapperDepartamento,
  Papel,
  ProvedorLdap,
  ResultadoFluxo,
  Saude,
  Segredo,
  SegurancaUsuario,
  Sessao,
  Status,
  Usuario,
  UsuariosFederados,
} from '../core/api/modelos';

const saude: Saude = {
  estado: 'ATIVO',
  versao: '26.8.2',
  latenciaMs: 3.7,
  detalhe: 'realm lab no ar',
};

const status: Status = {
  versao: '26.8.2',
  discovery: {
    issuer: 'http://localhost:28400/realms/lab',
    authorizationEndpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/auth',
    tokenEndpoint: 'http://keycloak:28400/realms/lab/protocol/openid-connect/token',
    jwksUri: 'http://keycloak:28400/realms/lab/protocol/openid-connect/certs',
    userinfoEndpoint: 'http://keycloak:28400/realms/lab/protocol/openid-connect/userinfo',
    introspectionEndpoint:
      'http://keycloak:28400/realms/lab/protocol/openid-connect/token/introspect',
    revocationEndpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/revoke',
    endSessionEndpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/logout',
    deviceAuthorizationEndpoint:
      'http://localhost:28400/realms/lab/protocol/openid-connect/auth/device',
    grantTypes: ['authorization_code', 'client_credentials', 'implicit', 'password'],
    codeChallengeMethods: ['plain', 'S256'],
    escopos: ['openid', 'offline_access', 'kc-admin-api', 'service_account'],
    documento: {
      issuer: 'http://localhost:28400/realms/lab',
      authorization_endpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/auth',
      token_endpoint: 'http://keycloak:28400/realms/lab/protocol/openid-connect/token',
      introspection_endpoint:
        'http://keycloak:28400/realms/lab/protocol/openid-connect/token/introspect',
      userinfo_endpoint: 'http://keycloak:28400/realms/lab/protocol/openid-connect/userinfo',
      end_session_endpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/logout',
      frontchannel_logout_session_supported: true,
      frontchannel_logout_supported: true,
      jwks_uri: 'http://keycloak:28400/realms/lab/protocol/openid-connect/certs',
      check_session_iframe:
        'http://localhost:28400/realms/lab/protocol/openid-connect/login-status-iframe.html',
      grant_types_supported: ['authorization_code', 'client_credentials', 'implicit', 'password'],
      acr_values_supported: ['0', '1'],
      response_types_supported: ['code', 'none', 'id_token', 'token'],
      subject_types_supported: ['public', 'pairwise'],
      prompt_values_supported: ['none', 'login', 'consent'],
      id_token_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      id_token_encryption_alg_values_supported: [
        'ECDH-ES+A256KW',
        'ECDH-ES+A192KW',
        'ECDH-ES+A128KW',
        'RSA-OAEP',
      ],
      id_token_encryption_enc_values_supported: ['A256GCM', 'A192GCM', 'A128GCM', 'A128CBC-HS256'],
      userinfo_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      userinfo_encryption_alg_values_supported: [
        'ECDH-ES+A256KW',
        'ECDH-ES+A192KW',
        'ECDH-ES+A128KW',
        'RSA-OAEP',
      ],
      userinfo_encryption_enc_values_supported: ['A256GCM', 'A192GCM', 'A128GCM', 'A128CBC-HS256'],
      request_object_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      request_object_encryption_alg_values_supported: [
        'ECDH-ES+A256KW',
        'ECDH-ES+A192KW',
        'ECDH-ES+A128KW',
        'RSA-OAEP',
      ],
      request_object_encryption_enc_values_supported: [
        'A256GCM',
        'A192GCM',
        'A128GCM',
        'A128CBC-HS256',
      ],
      response_modes_supported: ['query', 'fragment', 'form_post', 'query.jwt'],
      registration_endpoint:
        'http://keycloak:28400/realms/lab/clients-registrations/openid-connect',
      token_endpoint_auth_methods_supported: [
        'private_key_jwt',
        'client_secret_basic',
        'client_secret_post',
        'tls_client_auth',
      ],
      token_endpoint_auth_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      introspection_endpoint_auth_methods_supported: [
        'private_key_jwt',
        'client_secret_basic',
        'client_secret_post',
        'tls_client_auth',
      ],
      introspection_endpoint_auth_signing_alg_values_supported: [
        'PS384',
        'RS384',
        'EdDSA',
        'ES384',
      ],
      authorization_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      authorization_encryption_alg_values_supported: [
        'ECDH-ES+A256KW',
        'ECDH-ES+A192KW',
        'ECDH-ES+A128KW',
        'RSA-OAEP',
      ],
      authorization_encryption_enc_values_supported: [
        'A256GCM',
        'A192GCM',
        'A128GCM',
        'A128CBC-HS256',
      ],
      claims_supported: ['iss', 'sub', 'aud', 'exp'],
      claim_types_supported: ['normal'],
      claims_parameter_supported: true,
      scopes_supported: ['openid', 'offline_access', 'kc-admin-api', 'service_account'],
      request_parameter_supported: true,
      request_uri_parameter_supported: true,
      require_request_uri_registration: true,
      code_challenge_methods_supported: ['plain', 'S256'],
      tls_client_certificate_bound_access_tokens: true,
      dpop_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      revocation_endpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/revoke',
      revocation_endpoint_auth_methods_supported: [
        'private_key_jwt',
        'client_secret_basic',
        'client_secret_post',
        'tls_client_auth',
      ],
      revocation_endpoint_auth_signing_alg_values_supported: ['PS384', 'RS384', 'EdDSA', 'ES384'],
      backchannel_logout_supported: true,
      backchannel_logout_session_supported: true,
      device_authorization_endpoint:
        'http://localhost:28400/realms/lab/protocol/openid-connect/auth/device',
      backchannel_token_delivery_modes_supported: ['poll', 'ping'],
      backchannel_authentication_endpoint:
        'http://keycloak:28400/realms/lab/protocol/openid-connect/ext/ciba/auth',
      backchannel_authentication_request_signing_alg_values_supported: [
        'PS384',
        'RS384',
        'EdDSA',
        'ES384',
      ],
      require_pushed_authorization_requests: false,
      pushed_authorization_request_endpoint:
        'http://keycloak:28400/realms/lab/protocol/openid-connect/ext/par/request',
      mtls_endpoint_aliases: {
        token_endpoint: 'http://keycloak:28400/realms/lab/protocol/openid-connect/token',
        revocation_endpoint: 'http://localhost:28400/realms/lab/protocol/openid-connect/revoke',
        introspection_endpoint:
          'http://keycloak:28400/realms/lab/protocol/openid-connect/token/introspect',
        device_authorization_endpoint:
          'http://localhost:28400/realms/lab/protocol/openid-connect/auth/device',
        registration_endpoint:
          'http://keycloak:28400/realms/lab/clients-registrations/openid-connect',
        userinfo_endpoint: 'http://keycloak:28400/realms/lab/protocol/openid-connect/userinfo',
        pushed_authorization_request_endpoint:
          'http://keycloak:28400/realms/lab/protocol/openid-connect/ext/par/request',
        backchannel_authentication_endpoint:
          'http://keycloak:28400/realms/lab/protocol/openid-connect/ext/ciba/auth',
      },
      authorization_response_iss_parameter_supported: true,
    },
  },
  realm: {
    nome: 'lab',
    nomeExibicao: 'Loja Lab',
    loginComEmail: true,
    registro: false,
    forcaBruta: true,
    falhasMaximas: 5,
    politicaSenha: 'length(10) and digits(1) and notUsername',
    eventosLogin: true,
    eventosAdmin: true,
    sslExigido: 'external',
    accessTokenSegundos: 300,
    sessaoOciosaSegundos: 1800,
    remetenteEmail: 'nao-responda@lab.local',
  },
  contagens: {
    clients: 11,
    usuarios: 5,
    grupos: 4,
  },
  dependencias: [
    {
      nome: 'LLDAP (LDAP)',
      estado: 'ATIVO',
      detalhe: 'ldap://lldap:3890',
    },
    {
      nome: 'Mailpit',
      estado: 'ATIVO',
      detalhe: 'versão v1.35.0, 1 mensagem(ns)',
    },
  ],
};

const credenciais: Credenciais = {
  enderecos: [
    {
      nome: 'Frontend do lab',
      url: 'http://localhost:24400',
    },
    {
      nome: 'Console admin do Keycloak',
      url: 'http://localhost:28400/admin',
    },
    {
      nome: 'Conta do usuário (realm lab)',
      url: 'http://localhost:28400/realms/lab/account',
    },
    {
      nome: 'Discovery document',
      url: 'http://localhost:28400/realms/lab/.well-known/openid-configuration',
    },
  ],
  usuarios: [
    {
      usuario: 'ana',
      senha: 'senha-ana-123',
      origem: 'LOCAL',
      grupo: '/gerencia',
    },
    {
      usuario: 'bruno',
      senha: 'senha-bruno-123',
      origem: 'LOCAL',
      grupo: '/vendas',
    },
    {
      usuario: 'carla',
      senha: 'senha-carla-123',
      origem: 'LOCAL',
      grupo: '/clientes',
    },
    {
      usuario: 'diego',
      senha: 'senha-diego-123',
      origem: 'LDAP',
      grupo: '/lab-ldap-vendas',
    },
  ],
  clients: [
    {
      clientId: 'lab-spa',
      tipo: 'público (PKCE)',
      segredo: null,
    },
    {
      clientId: 'lab-bff',
      tipo: 'confidencial',
      segredo: 'lab-bff-segredo-de-estudo',
    },
    {
      clientId: 'lab-servico',
      tipo: 'confidencial (service account)',
      segredo: 'lab-servico-segredo-de-estudo',
    },
    {
      clientId: 'lab-dispositivo',
      tipo: 'público (device flow)',
      segredo: null,
    },
  ],
  admin: {
    usuario: 'admin',
    senha: 'admin-lab-senha',
  },
  comandos: [
    'docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:28400 --realm master --user admin --password admin-lab-senha',
    'docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh get clients -r lab --fields clientId,publicClient',
    'curl -s http://localhost:28400/realms/lab/.well-known/openid-configuration | jq',
    'curl -s -X POST http://localhost:28400/realms/lab/protocol/openid-connect/token -d grant_type=client_credentials -d client_id=lab-servico -d client_secret=lab-servico-segredo-de-estudo | jq',
  ],
};

const clients: Cliente[] = [
  {
    id: '8b6f20dc-f3e9-463d-89b0-9a0df8a3de4f',
    clientId: 'lab-api',
    nome: 'API da loja (resource server)',
    descricao:
      'Representa a API protegida: é a audiência dos tokens e dona dos client roles. Todos os fluxos desligados.',
    publico: false,
    fluxoPadrao: false,
    fluxoDireto: false,
    contasServico: false,
    dispositivo: false,
    tokenExchange: false,
    pkce: null,
    redirectUris: [],
    webOrigins: [],
    postLogoutRedirectUris: [],
    backchannelLogoutUrl: null,
    escoposPadrao: null,
    escoposOpcionais: null,
  },
  {
    id: '746cc006-3970-4346-961e-e94d8ae826da',
    clientId: 'lab-bff',
    nome: 'BFF da loja (confidencial)',
    descricao:
      'Backend for frontend: guarda o segredo, troca o code no servidor e recebe o backchannel logout.',
    publico: false,
    fluxoPadrao: true,
    fluxoDireto: false,
    contasServico: false,
    dispositivo: false,
    tokenExchange: true,
    pkce: 'S256',
    redirectUris: [
      'http://localhost:24400/v1/fluxos/callback',
      'http://localhost:24401/v1/fluxos/callback',
    ],
    webOrigins: ['http://localhost:24401', 'http://localhost:24400'],
    postLogoutRedirectUris: ['http://localhost:24400/*', 'http://localhost:24401/*'],
    backchannelLogoutUrl: 'http://backend:28280/v1/fluxos/backchannel-logout',
    escoposPadrao: null,
    escoposOpcionais: null,
  },
  {
    id: 'a2b4899f-2b6c-494b-ad36-3469ba7aa5ce',
    clientId: 'lab-dispositivo',
    nome: 'TV da loja (dispositivo)',
    descricao: 'Aparelho sem teclado: OAuth 2.0 Device Authorization Grant.',
    publico: true,
    fluxoPadrao: false,
    fluxoDireto: false,
    contasServico: false,
    dispositivo: true,
    tokenExchange: false,
    pkce: null,
    redirectUris: [],
    webOrigins: [],
    postLogoutRedirectUris: [],
    backchannelLogoutUrl: null,
    escoposPadrao: null,
    escoposOpcionais: null,
  },
  {
    id: '78bdc4e4-b55f-4db3-aa08-c2812988c306',
    clientId: 'lab-servico',
    nome: 'Serviço de faturamento',
    descricao: 'Serviço a serviço: só client credentials (service account), sem pessoas.',
    publico: false,
    fluxoPadrao: false,
    fluxoDireto: false,
    contasServico: true,
    dispositivo: false,
    tokenExchange: false,
    pkce: null,
    redirectUris: [],
    webOrigins: [],
    postLogoutRedirectUris: [],
    backchannelLogoutUrl: null,
    escoposPadrao: null,
    escoposOpcionais: null,
  },
];

const segredoBff: Segredo = {
  clientId: 'lab-bff',
  segredo: 'lab-bff-segredo-de-estudo',
  igualAoDoLab: true,
};

const clienteSpa: Cliente = {
  id: 'c0eba981-62a7-4e00-8e8e-d1664456716b',
  clientId: 'lab-spa',
  nome: 'SPA da loja (público)',
  descricao: 'Aplicação no navegador: sem segredo, protegida por PKCE S256.',
  publico: true,
  fluxoPadrao: true,
  fluxoDireto: false,
  contasServico: false,
  dispositivo: false,
  tokenExchange: false,
  pkce: 'S256',
  redirectUris: ['http://localhost:24401/*', 'http://localhost:24400/*'],
  webOrigins: ['http://localhost:24401', 'http://localhost:24400'],
  postLogoutRedirectUris: ['http://localhost:24400/*', 'http://localhost:24401/*'],
  backchannelLogoutUrl: null,
  escoposPadrao: ['acr', 'basic', 'email', 'lab-api-audience'],
  escoposOpcionais: ['address', 'microprofile-jwt', 'offline_access', 'organization'],
};

const clienteBff: Cliente = {
  id: '746cc006-3970-4346-961e-e94d8ae826da',
  clientId: 'lab-bff',
  nome: 'BFF da loja (confidencial)',
  descricao:
    'Backend for frontend: guarda o segredo, troca o code no servidor e recebe o backchannel logout.',
  publico: false,
  fluxoPadrao: true,
  fluxoDireto: false,
  contasServico: false,
  dispositivo: false,
  tokenExchange: true,
  pkce: 'S256',
  redirectUris: [
    'http://localhost:24400/v1/fluxos/callback',
    'http://localhost:24401/v1/fluxos/callback',
  ],
  webOrigins: ['http://localhost:24401', 'http://localhost:24400'],
  postLogoutRedirectUris: ['http://localhost:24400/*', 'http://localhost:24401/*'],
  backchannelLogoutUrl: 'http://backend:28280/v1/fluxos/backchannel-logout',
  escoposPadrao: ['acr', 'basic', 'email', 'lab-api-audience'],
  escoposOpcionais: ['address', 'microprofile-jwt', 'offline_access', 'organization'],
};

const resultadoFluxo: ResultadoFluxo = {
  state: 'teste',
  client: 'lab-bff',
  situacao: 'CONCLUIDO',
  tentativas: 1,
  erro: null,
  usuario: 'ana',
  tokens: {
    accessToken:
      'eyJhbGciOiAiUlMyNTYiLCAidHlwIjogIkpXVCIsICJraWQiOiAiY2hhdmUtZGUtdGVzdGUifQ.eyJleHAiOiAxNzk3MTA2MDE1LCAiaWF0IjogMTc5NzEwNTcxNSwgImF1dGhfdGltZSI6IDE3OTcxMDU3MTUsICJqdGkiOiAib25ydGFjOjk0MzgzM2UxLTQ5MGQtMmJjNS03ZThjLTIyNTk4MjZkMDdhNyIsICJpc3MiOiAiaHR0cDovL2xvY2FsaG9zdDoyODQwMC9yZWFsbXMvbGFiIiwgImF1ZCI6ICJsYWItYXBpIiwgInN1YiI6ICJhMDFmYmI1MC1jYWY3LTRhZDUtYmY3Mi1kMjJiMDhkMmJjMzYiLCAidHlwIjogIkJlYXJlciIsICJhenAiOiAibGFiLWJmZiIsICJzaWQiOiAiOGRPb0paejA2QjQ5QWZUZld4SjRPdklHIiwgImFjciI6ICJzZW5oYSIsICJhbGxvd2VkLW9yaWdpbnMiOiBbImh0dHA6Ly9sb2NhbGhvc3Q6MjQ0MDEiLCAiaHR0cDovL2xvY2FsaG9zdDoyNDQwMCJdLCAicmVhbG1fYWNjZXNzIjogeyJyb2xlcyI6IFsidmVuZGVkb3IiLCAib2ZmbGluZV9hY2Nlc3MiLCAiZGVmYXVsdC1yb2xlcy1sYWIiLCAidW1hX2F1dGhvcml6YXRpb24iLCAiZ2VyZW50ZSJdfSwgInJlc291cmNlX2FjY2VzcyI6IHsiYWNjb3VudCI6IHsicm9sZXMiOiBbIm1hbmFnZS1hY2NvdW50IiwgIm1hbmFnZS1hY2NvdW50LWxpbmtzIiwgInZpZXctcHJvZmlsZSJdfX0sICJzY29wZSI6ICJvcGVuaWQgZW1haWwgcHJvZmlsZSIsICJlbWFpbF92ZXJpZmllZCI6IHRydWUsICJuYW1lIjogIkFuYSBHZXJlbnRlIiwgInByZWZlcnJlZF91c2VybmFtZSI6ICJhbmEiLCAiZ2l2ZW5fbmFtZSI6ICJBbmEiLCAiZmFtaWx5X25hbWUiOiAiR2VyZW50ZSIsICJlbWFpbCI6ICJhbmFAbGFiLmxvY2FsIn0.assinatura-de-teste',
    idToken:
      'eyJhbGciOiAiUlMyNTYiLCAidHlwIjogIkpXVCIsICJraWQiOiAiY2hhdmUtZGUtdGVzdGUifQ.eyJleHAiOiAxNzk3MTA2MDE1LCAiaWF0IjogMTc5NzEwNTcxNSwgImF1dGhfdGltZSI6IDE3OTcxMDU3MTUsICJqdGkiOiAiZDJjODMxNzgtOGM4Ny0zNmE4LWUxY2ItNjhlMTViZGUxNTNlIiwgImlzcyI6ICJodHRwOi8vbG9jYWxob3N0OjI4NDAwL3JlYWxtcy9sYWIiLCAiYXVkIjogImxhYi1iZmYiLCAic3ViIjogImEwMWZiYjUwLWNhZjctNGFkNS1iZjcyLWQyMmIwOGQyYmMzNiIsICJ0eXAiOiAiSUQiLCAiYXpwIjogImxhYi1iZmYiLCAibm9uY2UiOiAiNmxJV0t1TW0yRG1uYXhMNDNTaDFEdyIsICJzaWQiOiAiOGRPb0paejA2QjQ5QWZUZld4SjRPdklHIiwgImF0X2hhc2giOiAiOVN4ZXc1bXB2aTlDX3BYQVJRV3hNUSIsICJhY3IiOiAic2VuaGEiLCAiZW1haWxfdmVyaWZpZWQiOiB0cnVlLCAibmFtZSI6ICJBbmEgR2VyZW50ZSIsICJwcmVmZXJyZWRfdXNlcm5hbWUiOiAiYW5hIiwgImdpdmVuX25hbWUiOiAiQW5hIiwgImZhbWlseV9uYW1lIjogIkdlcmVudGUiLCAiZW1haWwiOiAiYW5hQGxhYi5sb2NhbCJ9.assinatura-de-teste',
    refreshToken:
      'eyJhbGciOiAiUlMyNTYiLCAidHlwIjogIkpXVCIsICJraWQiOiAiY2hhdmUtZGUtdGVzdGUifQ.eyJleHAiOiAxNzk3MTA3NTE1LCAiaWF0IjogMTc5NzEwNTcxNSwgImp0aSI6ICI2NWViZThiMi00NjU1LTA5YTQtNjE4NC02OWNkOGYzMzQ0ZGQiLCAiaXNzIjogImh0dHA6Ly9sb2NhbGhvc3Q6Mjg0MDAvcmVhbG1zL2xhYiIsICJhdWQiOiAiaHR0cDovL2xvY2FsaG9zdDoyODQwMC9yZWFsbXMvbGFiIiwgInN1YiI6ICJhMDFmYmI1MC1jYWY3LTRhZDUtYmY3Mi1kMjJiMDhkMmJjMzYiLCAidHlwIjogIlJlZnJlc2giLCAiYXpwIjogImxhYi1iZmYiLCAic2lkIjogIjhkT29KWnowNkI0OUFmVGZXeEo0T3ZJRyIsICJzY29wZSI6ICJvcGVuaWQgcm9sZXMgYmFzaWMgd2ViLW9yaWdpbnMgZW1haWwgcHJvZmlsZSBhY3IgbGFiLWFwaS1hdWRpZW5jZSIsICJhdWRfeCI6ICJsYWItYXBpIiwgInByb3YiOiAiZGVmYXVsdCJ9.assinatura-de-teste',
    tipo: 'Bearer',
    expiraEmSegundos: 300,
    refreshExpiraEmSegundos: 1800,
    escopo: 'openid email profile',
  },
  claimsAccess: {
    exp: 1797106015,
    iat: 1797105715,
    auth_time: 1797105715,
    jti: 'onrtac:943833e1-490d-2bc5-7e8c-2259826d07a7',
    iss: 'http://localhost:28400/realms/lab',
    aud: 'lab-api',
    sub: 'a01fbb50-caf7-4ad5-bf72-d22b08d2bc36',
    typ: 'Bearer',
    azp: 'lab-bff',
    sid: '8dOoJZz06B49AfTfWxJ4OvIG',
    acr: 'senha',
    'allowed-origins': ['http://localhost:24401', 'http://localhost:24400'],
    realm_access: {
      roles: ['vendedor', 'offline_access', 'default-roles-lab', 'uma_authorization'],
    },
    resource_access: {
      account: {
        roles: ['manage-account', 'manage-account-links', 'view-profile'],
      },
    },
    scope: 'openid email profile',
    email_verified: true,
    name: 'Ana Gerente',
    preferred_username: 'ana',
    given_name: 'Ana',
    family_name: 'Gerente',
    email: 'ana@lab.local',
  },
  claimsId: {
    exp: 1797106015,
    iat: 1797105715,
    auth_time: 1797105715,
    jti: 'd2c83178-8c87-36a8-e1cb-68e15bde153e',
    iss: 'http://localhost:28400/realms/lab',
    aud: 'lab-bff',
    sub: 'a01fbb50-caf7-4ad5-bf72-d22b08d2bc36',
    typ: 'ID',
    azp: 'lab-bff',
    nonce: '6lIWKuMm2DmnaxL43Sh1Dw',
    sid: '8dOoJZz06B49AfTfWxJ4OvIG',
    at_hash: '9Sxew5mpvi9C_pXARQWxMQ',
    acr: 'senha',
    email_verified: true,
    name: 'Ana Gerente',
    preferred_username: 'ana',
    given_name: 'Ana',
    family_name: 'Gerente',
    email: 'ana@lab.local',
  },
};

const anatomia: AnatomiaToken = {
  cabecalho: {
    alg: 'RS256',
    typ: 'JWT',
    kid: 'chave-de-teste',
  },
  payload: {
    exp: 1797106015,
    iat: 1797105715,
    auth_time: 1797105715,
    jti: 'onrtac:943833e1-490d-2bc5-7e8c-2259826d07a7',
    iss: 'http://localhost:28400/realms/lab',
    aud: 'lab-api',
    sub: 'a01fbb50-caf7-4ad5-bf72-d22b08d2bc36',
    typ: 'Bearer',
    azp: 'lab-bff',
    sid: '8dOoJZz06B49AfTfWxJ4OvIG',
    acr: 'senha',
    'allowed-origins': ['http://localhost:24401', 'http://localhost:24400'],
    realm_access: {
      roles: ['vendedor', 'offline_access', 'default-roles-lab', 'uma_authorization'],
    },
    resource_access: {
      account: {
        roles: ['manage-account', 'manage-account-links', 'view-profile'],
      },
    },
    scope: 'openid email profile',
    email_verified: true,
    name: 'Ana Gerente',
    preferred_username: 'ana',
    given_name: 'Ana',
    family_name: 'Gerente',
    email: 'ana@lab.local',
  },
  partes: {
    cabecalho: 'eyJhbGciOiAiUlMyNTYiLCAidHlwIjogIkpXVCIsICJraWQiOiAiY2hhdmUtZGUtdGVzdGUifQ',
    payload:
      'eyJleHAiOiAxNzk3MTA2MDE1LCAiaWF0IjogMTc5NzEwNTcxNSwgImF1dGhfdGltZSI6IDE3OTcxMDU3MTUsICJqdGkiOiAib25ydGFjOjk0MzgzM2UxLTQ5MGQtMmJjNS03ZThjLTIyNTk4MjZkMDdhNyIsICJpc3MiOiAiaHR0cDovL2xvY2FsaG9zdDoyODQwMC9yZWFsbXMvbGFiIiwgImF1ZCI6ICJsYWItYXBpIiwgInN1YiI6ICJhMDFmYmI1MC1jYWY3LTRhZDUtYmY3Mi1kMjJiMDhkMmJjMzYiLCAidHlwIjogIkJlYXJlciIsICJhenAiOiAibGFiLWJmZiIsICJzaWQiOiAiOGRPb0paejA2QjQ5QWZUZld4SjRPdklHIiwgImFjciI6ICJzZW5oYSIsICJhbGxvd2VkLW9yaWdpbnMiOiBbImh0dHA6Ly9sb2NhbGhvc3Q6MjQ0MDEiLCAiaHR0cDovL2xvY2FsaG9zdDoyNDQwMCJdLCAicmVhbG1fYWNjZXNzIjogeyJyb2xlcyI6IFsidmVuZGVkb3IiLCAib2ZmbGluZV9hY2Nlc3MiLCAiZGVmYXVsdC1yb2xlcy1sYWIiLCAidW1hX2F1dGhvcml6YXRpb24iLCAiZ2VyZW50ZSJdfSwgInJlc291cmNlX2FjY2VzcyI6IHsiYWNjb3VudCI6IHsicm9sZXMiOiBbIm1hbmFnZS1hY2NvdW50IiwgIm1hbmFnZS1hY2NvdW50LWxpbmtzIiwgInZpZXctcHJvZmlsZSJdfX0sICJzY29wZSI6ICJvcGVuaWQgZW1haWwgcHJvZmlsZSIsICJlbWFpbF92ZXJpZmllZCI6IHRydWUsICJuYW1lIjogIkFuYSBHZXJlbnRlIiwgInByZWZlcnJlZF91c2VybmFtZSI6ICJhbmEiLCAiZ2l2ZW5fbmFtZSI6ICJBbmEiLCAiZmFtaWx5X25hbWUiOiAiR2VyZW50ZSIsICJlbWFpbCI6ICJhbmFAbGFiLmxvY2FsIn0',
    assinatura: 'assinatura-de-teste',
  },
  algoritmo: 'RS256',
  kid: 'chave-de-teste',
  tipo: 'Bearer',
  assinaturaValida: true,
  motivo:
    'Assinatura RS256 conferida com a chave pGSSdKS-klCzQ3QkizvDxYL5bFTs6rwSWkHrDNV-iEQ da JWKS',
  chave: {
    kid: 'chave-de-teste',
    kty: 'RSA',
    alg: 'RS256',
    use: 'sig',
    modulo: '6MPGWsiZX_l0ce_R-HK8jMX6…',
  },
  emitidoEm: '2026-12-12T20:01:55Z',
  expiraEm: '2026-12-12T20:06:55Z',
  segundosRestantes: 299,
};

const audiencia: Audiencia = {
  ligada: true,
  scope: 'lab-api-audience',
  mapper: 'lab-api-audience-mapper',
};

const usuarios: Usuario[] = [
  {
    id: 'a01fbb50-caf7-4ad5-bf72-d22b08d2bc36',
    usuario: 'ana',
    email: 'ana@lab.local',
    emailVerificado: true,
    ativo: true,
    nome: 'Ana Gerente',
    origem: 'LOCAL',
    federacao: null,
    grupos: ['/gerencia'],
    papeisRealm: ['default-roles-lab'],
    atributos: {},
    acoesRequeridas: [],
  },
  {
    id: 'a51ca378-512a-4d2f-8c10-699edc847814',
    usuario: 'bruno',
    email: 'bruno@lab.local',
    emailVerificado: true,
    ativo: true,
    nome: 'Bruno Vendedor',
    origem: 'LOCAL',
    federacao: null,
    grupos: ['/vendas'],
    papeisRealm: ['default-roles-lab'],
    atributos: {},
    acoesRequeridas: [],
  },
  {
    id: '05681839-42cb-4b52-8be0-7af86b081701',
    usuario: 'carla',
    email: 'carla@lab.local',
    emailVerificado: true,
    ativo: true,
    nome: 'Carla Cliente',
    origem: 'LOCAL',
    federacao: null,
    grupos: ['/clientes'],
    papeisRealm: ['default-roles-lab'],
    atributos: {},
    acoesRequeridas: [],
  },
  {
    id: 'b72f53cb-73f6-4c4f-b3d1-8028ab4d2a84',
    usuario: 'diego',
    email: 'diego@lab.local',
    emailVerificado: true,
    ativo: true,
    nome: 'Diego Diretório',
    origem: 'LDAP',
    federacao: 'PUmy3QcPShSRFQlUSJ8B7w',
    grupos: ['/lab-ldap-vendas'],
    papeisRealm: ['default-roles-lab'],
    atributos: {
      LDAP_ENTRY_DN: ['uid=diego,ou=people,dc=lab,dc=local'],
      LDAP_ID: ['diego'],
      createTimestamp: ['20261212194433Z'],
      modifyTimestamp: ['20261212194433Z'],
    },
    acoesRequeridas: [],
  },
];

const grupos: Grupo[] = [
  {
    id: 'eea79247-6530-4460-86af-701243024aae',
    nome: 'clientes',
    caminho: '/clientes',
    papeisRealm: ['cliente'],
  },
  {
    id: '3fabb958-d952-42a7-b68b-d3ee00087c5e',
    nome: 'gerencia',
    caminho: '/gerencia',
    papeisRealm: ['gerente'],
  },
  {
    id: '9253db82-37a0-46a1-81d6-7ade39bcad42',
    nome: 'lab-ldap-vendas',
    caminho: '/lab-ldap-vendas',
    papeisRealm: [],
  },
  {
    id: 'f42f733a-9b92-4044-adca-6b0127afcd6f',
    nome: 'vendas',
    caminho: '/vendas',
    papeisRealm: ['vendedor'],
  },
];

const papeis: Papel[] = [
  {
    nome: 'cliente',
    descricao: 'Compra na loja e acompanha os próprios pedidos',
    composto: false,
    compostos: [],
  },
  {
    nome: 'default-roles-lab',
    descricao: '${role_default-roles}',
    composto: true,
    compostos: ['manage-account', 'offline_access', 'uma_authorization', 'view-profile'],
  },
  {
    nome: 'gerente',
    descricao: 'Gerencia a loja (composto: inclui vendedor)',
    composto: true,
    compostos: ['vendedor'],
  },
  {
    nome: 'offline_access',
    descricao: '${role_offline-access}',
    composto: false,
    compostos: [],
  },
];

const mapperDepartamento: MapperDepartamento = {
  ligado: false,
  scope: 'lab-api-audience',
  claim: 'departamento',
};

const provedor: ProvedorLdap = {
  id: 'PUmy3QcPShSRFQlUSJ8B7w',
  nome: 'lab-lldap',
  fornecedor: 'other',
  url: 'ldap://lldap:3890',
  usersDn: 'ou=people,dc=lab,dc=local',
  bindDn: 'uid=admin,ou=people,dc=lab,dc=local',
  filtroUsuarios: '(!(uid=admin))',
  modoEdicao: 'READ_ONLY',
  importar: true,
  mappers: [
    {
      nome: 'Kerberos principal attribute mapper',
      tipo: 'kerberos-principal-attribute-mapper',
    },
    {
      nome: 'creation date',
      tipo: 'user-attribute-ldap-mapper',
    },
    {
      nome: 'email',
      tipo: 'user-attribute-ldap-mapper',
    },
    {
      nome: 'first name',
      tipo: 'user-attribute-ldap-mapper',
    },
  ],
};

const entradasLdap: EntradaLdap[] = [
  {
    dn: 'uid=diego,ou=people,dc=lab,dc=local',
    uid: 'diego',
    nome: 'Diego Diretório',
    email: 'diego@lab.local',
    grupos: ['cn=lab-ldap-vendas,ou=groups,dc=lab,dc=local'],
  },
];

const federados: UsuariosFederados = {
  noKeycloak: [
    {
      usuario: 'diego',
      id: 'b72f53cb-73f6-4c4f-b3d1-8028ab4d2a84',
      federacao: 'PUmy3QcPShSRFQlUSJ8B7w',
      criadoEm: '2026-12-12T19:46:45.214Z',
    },
    {
      usuario: 'elisa',
      id: 'de77f421-408a-457a-8b94-c10f2f0a3ce6',
      federacao: 'PUmy3QcPShSRFQlUSJ8B7w',
      criadoEm: '2026-12-12T19:46:45.224Z',
    },
  ],
  soNoLdap: [],
};

const acoesRequeridas: AcaoRequerida[] = [
  {
    alias: 'TERMS_AND_CONDITIONS',
    nome: 'Terms and Conditions',
    habilitada: false,
    padrao: false,
    prioridade: 20,
  },
  {
    alias: 'UPDATE_PROFILE',
    nome: 'Update Profile',
    habilitada: true,
    padrao: false,
    prioridade: 40,
  },
  {
    alias: 'VERIFY_EMAIL',
    nome: 'Verify Email',
    habilitada: true,
    padrao: false,
    prioridade: 50,
  },
  {
    alias: 'CONFIGURE_TOTP',
    nome: 'Configure OTP',
    habilitada: true,
    padrao: false,
    prioridade: 54,
  },
];

const stepUp: FluxoStepUp = {
  alias: 'lab-navegador-step-up',
  usadoPor: ['lab-bff'],
  mapaAcr: {
    senha: 1,
    mfa: 2,
  },
  execucoes: [
    {
      nivel: 0,
      nome: 'Cookie',
      provedor: 'auth-cookie',
      requisito: 'ALTERNATIVE',
    },
    {
      nivel: 0,
      nome: 'lab-step-up-formularios',
      provedor: 'subfluxo',
      requisito: 'ALTERNATIVE',
    },
    {
      nivel: 1,
      nome: 'lab-step-up-nivel-1',
      provedor: 'subfluxo',
      requisito: 'CONDITIONAL',
    },
    {
      nivel: 2,
      nome: 'Condition - Level of Authentication',
      provedor: 'conditional-level-of-authentication',
      requisito: 'REQUIRED',
    },
  ],
};

const emails: EmailResumo[] = [
  {
    id: '6EPOKhz9CteG5Y7u6o2tI9',
    de: 'nao-responda@lab.local',
    para: ['carla@lab.local'],
    assunto: 'Atualize sua conta',
    criadoEm: '2026-12-12T19:51:21.425Z',
    trecho:
      'Um administrador solicitou que você atualize sua conta Loja Lab com a(s) seguinte(s) etapa(s): Atualizar Senha. Clique no link abaixo para iniciar o processo. Link para atualizar a conta Este link ir...',
  },
];

const forcaBruta: ForcaBruta = {
  usuario: 'carla',
  bloqueado: false,
  falhas: 0,
  ultimaFalha: null,
  ultimoIp: null,
};

const seguranca: SegurancaUsuario = {
  usuario: 'carla',
  id: '05681839-42cb-4b52-8be0-7af86b081701',
  acoesRequeridas: [],
  credenciais: [
    {
      id: '77edb66a-fda3-4efb-aae2-5f03e1163030',
      tipo: 'password',
      rotulo: null,
      criadaEm: '2026-12-12T19:44:33.688Z',
    },
  ],
};

const sessoes: Sessao[] = [
  {
    id: '8dOoJZz06B49AfTfWxJ4OvIG',
    usuario: 'ana',
    ip: '172.18.0.1',
    inicio: '2026-12-12T20:01:55Z',
    ultimoAcesso: '2026-12-12T20:01:55Z',
    clients: ['lab-bff'],
  },
  {
    id: 'z5PcrSkvIIcU9euTpe-Nb6Tp',
    usuario: 'bruno',
    ip: '172.18.0.1',
    inicio: '2026-12-12T19:51:22Z',
    ultimoAcesso: '2026-12-12T19:51:22Z',
    clients: ['lab-bff'],
  },
  {
    id: 'cdAcMrn3OG81sjF1BJijy4Lw',
    usuario: 'diego',
    ip: '172.18.0.1',
    inicio: '2026-12-12T19:51:21Z',
    ultimoAcesso: '2026-12-12T19:51:21Z',
    clients: ['lab-spa'],
  },
  {
    id: 'vxOGcwCxEC8Swq66ZcCmiLix',
    usuario: 'bruno',
    ip: '172.18.0.1',
    inicio: '2026-12-12T19:51:09Z',
    ultimoAcesso: '2026-12-12T19:51:20Z',
    clients: ['lab-dispositivo'],
  },
];

const eventosLogin: EventoLogin[] = [
  {
    hora: '2026-12-12T20:01:55.926Z',
    tipo: 'CODE_TO_TOKEN',
    usuario: 'ana',
    client: 'lab-bff',
    ip: '172.18.0.6',
    sessao: '8dOoJZz06B49AfTfWxJ4OvIG',
    erro: null,
    detalhes: {
      refresh_token_provider_id: 'default',
      token_id: 'onrtac:943833e1-490d-2bc5-7e8c-2259826d07a7',
      grant_type: 'authorization_code',
      refresh_token_type: 'Refresh',
      scope: 'openid email profile',
      refresh_token_id: '65ebe8b2-4655-09a4-6184-69cd8f3344dd',
      code_id: '8dOoJZz06B49AfTfWxJ4OvIG',
      client_auth_method: 'client-secret',
    },
  },
  {
    hora: '2026-12-12T20:01:55.908Z',
    tipo: 'LOGIN',
    usuario: 'ana',
    client: 'lab-bff',
    ip: '172.18.0.1',
    sessao: '8dOoJZz06B49AfTfWxJ4OvIG',
    erro: null,
    detalhes: {
      auth_method: 'openid-connect',
      auth_type: 'code',
      response_type: 'code',
      redirect_uri: 'http://localhost:24400/v1/fluxos/callback',
      consent: 'no_consent_required',
      code_id: '8dOoJZz06B49AfTfWxJ4OvIG',
      username: 'ana',
      response_mode: 'query',
    },
  },
  {
    hora: '2026-12-12T19:51:59.445Z',
    tipo: 'CLIENT_LOGIN',
    usuario: 'service-account-lab-servico',
    client: 'lab-servico',
    ip: '172.18.0.1',
    sessao: null,
    erro: null,
    detalhes: {
      token_id: 'trrtcc:5ea7700d-d29e-77f1-114e-865eda492eda',
      grant_type: 'client_credentials',
      scope: 'email profile',
      client_auth_method: 'client-secret',
      username: 'service-account-lab-servico',
    },
  },
  {
    hora: '2026-12-12T19:51:41.074Z',
    tipo: 'CLIENT_LOGIN',
    usuario: 'service-account-lab-servico',
    client: 'lab-servico',
    ip: '172.18.0.6',
    sessao: null,
    erro: null,
    detalhes: {
      token_id: 'trrtcc:4e7f11d6-4e82-d1fd-2bc6-16b102e2f194',
      grant_type: 'client_credentials',
      scope: 'email profile',
      client_auth_method: 'client-secret',
      username: 'service-account-lab-servico',
    },
  },
];

const eventosAdmin: EventoAdmin[] = [
  {
    hora: '2026-12-12T19:51:22.694Z',
    operacao: 'DELETE',
    recurso: 'USER_SESSION',
    caminho: 'sessions/ianOFQML66Z9khzKWrFDUAx2',
    autor: 'admin',
    ip: '172.18.0.6',
    representacao: '{"offline":false}',
    erro: null,
  },
  {
    hora: '2026-12-12T19:51:21.427Z',
    operacao: 'ACTION',
    recurso: 'USER',
    caminho: 'users/05681839-42cb-4b52-8be0-7af86b081701/execute-actions-email',
    autor: 'admin',
    ip: '172.18.0.6',
    representacao: null,
    erro: null,
  },
  {
    hora: '2026-12-12T19:51:20.998Z',
    operacao: 'ACTION',
    recurso: 'REALM',
    caminho: 'user-storage/PUmy3QcPShSRFQlUSJ8B7w/sync',
    autor: 'admin',
    ip: '172.18.0.6',
    representacao:
      '{"result":{"ignored":false,"added":0,"updated":2,"removed":0,"failed":0,"status":"0 imported users, 2 updated users"},"action":"triggerFullSync"}',
    erro: null,
  },
  {
    hora: '2026-12-12T19:44:33.945Z',
    operacao: 'CREATE',
    recurso: 'COMPONENT',
    caminho: 'components/081ba1ca-5ded-4ff0-986d-0762020fa1e8',
    autor: 'admin',
    ip: '172.18.0.6',
    representacao:
      '{"name":"grupos-ldap","providerId":"group-ldap-mapper","providerType":"org.keycloak.storage.ldap.mappers.LDAPStorageMapper","parentId":"PUmy3QcPShSRFQlUSJ8B7w","config":{"membership.attribute.type":["DN"],"group.name.ldap.attribute":["cn"],"preserve.group.inheritance":["false"],"membership.user.ldap.attribute":["uid"],"groups.dn":["ou=groups,dc=lab,dc=local"],"mode":["READ_ONLY"],"user.roles.retrieve.strategy":["LOAD_GROUPS_BY_MEMBER_ATTRIBUTE"],"groups.ldap.filter":["(cn=lab-*)"],"membership.ldap.attribute":["member"],"ignore.missing.groups":["false"],"group.object.classes":["groupOfUniqueNames"],"memberof.ldap.attribute":["memberOf"],"drop.non.existing.groups.during.sync":["false"]}}',
    erro: null,
  },
];

const backchannel: LogoutRecebido[] = [
  {
    id: 1,
    recebidoEm: '2026-12-12T19:51:22.677967045Z',
    sid: 'ianOFQML66Z9khzKWrFDUAx2',
    sub: 'a01fbb50-caf7-4ad5-bf72-d22b08d2bc36',
    usuario: 'ana',
    issuer: 'http://localhost:28400/realms/lab',
    audiencia: ['lab-bff'],
    eventos: {
      'http://schemas.openid.net/event/backchannel-logout': {},
    },
    assinaturaValida: true,
    valido: true,
    motivo:
      'Válido: assinatura conferida na JWKS (kid pGSSdKS-klCzQ3QkizvDxYL5bFTs6rwSWkHrDNV-iEQ), iss, aud, events e sid conferem',
    kid: 'pGSSdKS-klCzQ3QkizvDxYL5bFTs6rwSWkHrDNV-iEQ',
    cabecalho: {
      alg: 'RS256',
      typ: 'logout+jwt',
      kid: 'pGSSdKS-klCzQ3QkizvDxYL5bFTs6rwSWkHrDNV-iEQ',
    },
    payload: {
      exp: 1797105202,
      iat: 1797105082,
      jti: 'e57c787d-4b5a-c992-3cdf-2add9592208b',
      iss: 'http://localhost:28400/realms/lab',
      aud: 'lab-bff',
      sub: 'a01fbb50-caf7-4ad5-bf72-d22b08d2bc36',
      typ: 'Logout',
      sid: 'ianOFQML66Z9khzKWrFDUAx2',
      events: {
        'http://schemas.openid.net/event/backchannel-logout': {},
      },
    },
    chamada: {
      alvo: 'KEYCLOAK',
      cli: 'curl -s -X POST http://localhost:28280/v1/fluxos/backchannel-logout -d logout_token=eyJh••••',
      metodo: 'EVENTO',
      caminho: '/v1/fluxos/backchannel-logout',
      status: null,
      duracaoMs: 0.1,
      identidade: 'Keycloak (canal de trás)',
      cabecalhos: ['Content-Type: application/x-www-form-urlencoded'],
      corpo: 'logout_token=eyJh••••',
      resposta:
        '{"exp":1797105202,"iat":1797105082,"jti":"e57c787d-4b5a-c992-3cdf-2add9592208b","iss":"http://localhost:28400/realms/lab","aud":"lab-bff","sub":"a01fbb50-caf7-4ad5-bf72-d22b08d2bc36","typ":"Logout","sid":"ianOFQML66Z9khzKWrFDUAx2","events":{"http://schemas.openid.net/event/backchannel-logout":{}}}',
      erro: null,
    },
  },
];

/** Uma chamada real (troca do code no Keycloak) para o terminal ter o que mostrar. */
export const CHAMADA_EXEMPLO: Chamada = {
  alvo: 'KEYCLOAK',
  cli: 'curl -s -X POST http://localhost:28400/realms/lab/protocol/openid-connect/token -d grant_type=authorization_code -d code=c1da•••• -d redirect_uri=http://localhost:24400/v1/fluxos/callback -d code_verifier=1UuA•••• -d client_id=lab-bff -d client_secret=lab-••••',
  metodo: 'POST',
  caminho: '/realms/lab/protocol/openid-connect/token',
  status: 200,
  duracaoMs: 8.1,
  identidade: 'client lab-bff',
  cabecalhos: [],
  corpo:
    'grant_type=authorization_code&code=c1da••••&redirect_uri=http://localhost:24400/v1/fluxos/callback&code_verifier=1UuA••••&client_id=lab-bff&client_secret=lab-••••',
  resposta:
    '{"access_token":"eyJh••••","expires_in":300,"refresh_expires_in":1800,"refresh_token":"eyJh••••","token_type":"Bearer","id_token":"eyJh••••","not-before-policy":0,"session_state":"8dOoJZz06B49AfTfWxJ4OvIG","scope":"openid email profile"}',
  erro: null,
};

/** `dados` de cada requisição que as telas fazem ao abrir, por `MÉTODO caminho` (sem query string). */
export const RESPOSTAS: Record<string, unknown> = {
  'GET /v1/sistema/saude': saude,
  'GET /v1/sistema/status': status,
  'GET /v1/sistema/credenciais': credenciais,
  'GET /v1/clients': clients,
  'GET /v1/clients/lab-bff/segredo': segredoBff,
  'GET /v1/clients/lab-spa': clienteSpa,
  'GET /v1/clients/lab-bff': clienteBff,
  'GET /v1/fluxos/codigo/teste': resultadoFluxo,
  'POST /v1/tokens/decodificar': anatomia,
  'GET /v1/servicos/audiencia': audiencia,
  'GET /v1/usuarios': usuarios,
  'GET /v1/usuarios/grupos': grupos,
  'GET /v1/usuarios/papeis': papeis,
  'GET /v1/usuarios/mapper-departamento': mapperDepartamento,
  'GET /v1/federacao/provedor': provedor,
  'GET /v1/federacao/ldap': entradasLdap,
  'GET /v1/federacao/usuarios': federados,
  'GET /v1/autenticacao/acoes-requeridas': acoesRequeridas,
  'GET /v1/autenticacao/step-up': stepUp,
  'GET /v1/autenticacao/emails': emails,
  'GET /v1/autenticacao/forca-bruta/carla': forcaBruta,
  'GET /v1/autenticacao/usuarios/carla': seguranca,
  'GET /v1/eventos/sessoes': sessoes,
  'GET /v1/eventos/login': eventosLogin,
  'GET /v1/eventos/admin': eventosAdmin,
  'GET /v1/eventos/backchannel': backchannel,
};
