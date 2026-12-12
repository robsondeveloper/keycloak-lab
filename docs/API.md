# Keycloak Lab — contrato da API REST

Backend Quarkus em `http://localhost:28280`. Todos os recursos ficam sob **`/v1`**: `/v1/clients` é o
backend (porta 28280); o `caminho` de cada `Chamada` mostrada no terminal, como
`/admin/realms/lab/clients` ou `/realms/lab/protocol/openid-connect/token`, é a URL no Keycloak (porta
28400). Swagger e health check ficam em `http://localhost:28280/q/...`.

O backend fala com o Keycloak **sempre por HTTP** (`java.net.http.HttpClient`): os endpoints de protocolo
OIDC (`/realms/lab/protocol/openid-connect/*`) e a Admin REST API (`/admin/realms/...`). Não há
`keycloak-admin-client`. Também fala com o LLDAP (LDAP via JNDI e GraphQL), com o Mailpit (API REST) e
com a **própria API protegida** (`/v1/protegido/*`), para que 401 e 403 apareçam no terminal.

## Envelope didático

Toda resposta de sucesso vem embrulhada em `Resultado<T>`:

```jsonc
{
  "dados": { /* T */ },
  "chamadas": [ /* Chamada[] — na ordem em que aconteceram */ ],
  "duracaoMs": 14.7            // duração total da requisição no backend
}
```

```jsonc
// Chamada ao Keycloak (protocolo OIDC)
{
  "alvo": "KEYCLOAK",
  "cli": "curl -s -X POST http://localhost:28400/realms/lab/protocol/openid-connect/token -d grant_type=client_credentials -d client_id=lab-servico -d client_secret=lab-••••",
  "metodo": "POST",
  "caminho": "/realms/lab/protocol/openid-connect/token",
  "status": 200,
  "duracaoMs": 12.4,
  "identidade": "client lab-servico",
  "cabecalhos": ["Content-Type: application/x-www-form-urlencoded"],
  "corpo": "grant_type=client_credentials&client_id=lab-servico&client_secret=lab-••••",
  "resposta": "{\"access_token\":\"eyJh••••\",\"expires_in\":300,...}",
  "erro": null                 // null no sucesso e nos status que o backend esperava
}
// Chamada à Admin REST API
{ "alvo": "KEYCLOAK", "cli": "docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh get clients -r lab -q clientId=lab-bff",
  "metodo": "GET", "caminho": "/admin/realms/lab/clients?clientId=lab-bff", "status": 200, "identidade": "admin (master)", ... }
// LDAP (JNDI): operação do protocolo, base + filtro, código de resultado LDAP (0 = sucesso)
{ "alvo": "LDAP", "cli": "ldapsearch -H ldap://localhost:23890 -D \"uid=admin,ou=people,dc=lab,dc=local\" -W -b \"ou=people,dc=lab,dc=local\" \"(uid=diego)\"",
  "metodo": "SEARCH", "caminho": "ou=people,dc=lab,dc=local (uid=diego)", "status": 0, "identidade": "uid=admin", ... }
// GraphQL do LLDAP (só no preparar/recriar)
{ "alvo": "LLDAP", "cli": "curl -s -X POST http://localhost:27170/api/graphql -H \"Authorization: Bearer eyJh••••\" -d '{\"query\":\"...\"}'",
  "metodo": "POST", "caminho": "/api/graphql (createUser)", "status": 200, "identidade": "admin (lldap)", ... }
// API do Mailpit
{ "alvo": "MAILPIT", "cli": "curl -s http://localhost:28025/api/v1/messages", "metodo": "GET", "caminho": "/api/v1/messages", "status": 200, ... }
// Chamada do backend à própria API protegida
{ "alvo": "API", "cli": "curl -s -H \"Authorization: Bearer eyJh••••\" http://localhost:28280/v1/protegido/pedidos",
  "metodo": "GET", "caminho": "/v1/protegido/pedidos", "status": 403, "identidade": "token eyJh•••• (carla)", ... }
// Redirecionamento seguido pelo navegador (linha do tempo do fluxo de código)
{ "alvo": "NAVEGADOR", "cli": "http://localhost:28400/realms/lab/protocol/openid-connect/auth?client_id=lab-spa&...",
  "metodo": "GET", "caminho": "/realms/lab/protocol/openid-connect/auth?client_id=lab-spa&...", "status": 302, "identidade": "navegador", ... }
```

| Alvo | `metodo` | `caminho` | `status` |
|---|---|---|---|
| `KEYCLOAK`, `LLDAP`, `MAILPIT`, `API` | verbo HTTP | path + query no servidor | status HTTP |
| `LDAP` | `BIND`, `SEARCH`, `EXOP` (password modify) | DN base + filtro | código de resultado LDAP (`0`, `32`, `49`…) |
| `NAVEGADOR` | `GET` | URL que o navegador abriu | `302` (redirecionamento) ou `null` |
| Evento recebido (backchannel logout) | `EVENTO` | origem | `null` |

### Mascaramento

Aparecem como os 4 primeiros caracteres + `••••` (valores com menos de 8 caracteres viram `••••`):
`access_token`, `id_token`, `refresh_token`, `subject_token`, `logout_token`, `client_secret`, `secret`,
`code`, `code_verifier`, `device_code`, `password`, `token`, `refreshToken`, `value` de credenciais e
segredos, cabeçalhos `Authorization` e cookies `KEYCLOAK_*`, e **qualquer valor com formato de JWT**
(`eyJ…​.eyJ…​.…`). Vale para JSON, corpos `application/x-www-form-urlencoded` e para a CLI equivalente.
`corpo` e `resposta` são truncados em 4.000 caracteres, com o sufixo `… (+N caracteres)`.

Exceção didática: telas cujo objetivo é **mostrar** o segredo (tokens do fluxo de código, anatomia do
JWT, segredo de um client) devolvem o valor inteiro em `dados`; o terminal continua mascarado.

### Erros

```jsonc
{ "status": 400, "mensagem": "O Keycloak recusou: invalid_grant — Code not valid", "chamadas": [ /* até o erro */ ] }
```

| Situação | Status |
|---|---|
| Validação (Bean Validation) | 400 — formato padrão do Quarkus (`violations[]`), sem `chamadas` |
| Keycloak recusou (`invalid_grant`, `unauthorized_client`, conflito, `readOnly`) | 400 ou 409, com `error`/`error_description` ou `errorMessage` originais |
| Bloqueado pelo console do lab | 400 |
| Keycloak negou por autenticação/autorização | 401 / 403 |
| Não existe (realm, client, usuário, e-mail) | 404 |
| Keycloak, LLDAP ou Mailpit fora do ar | 503, com mensagem que orienta o aluno |
| Timeout | 504 |

Datas em ISO-8601 (`2026-12-12T15:04:05Z`). Durações em segundos inteiros (`expiraEmSegundos`).

---

## Sistema — `/v1/sistema`

### `GET /v1/sistema/saude` → `Resultado<Saude>`
Badge de status (o frontend chama em silêncio a cada 15 s). **Nunca falha.** Lê `GET /realms/lab`
(público).
```jsonc
{ "estado": "ATIVO", "versao": "26.8.2", "latenciaMs": 3.1, "detalhe": "realm lab no ar" }
// estado: "ATIVO" | "DEGRADADO" (Keycloak no ar, realm lab ausente) | "INDISPONIVEL"
```

### `GET /v1/sistema/status` → `Resultado<Status>`
Discovery document, versão (`GET /admin/serverinfo`), resumo do realm (`GET /admin/realms/lab`),
contagens e dependências (bind LDAP, `GET /api/v1/info` do Mailpit).
```jsonc
{
  "versao": "26.8.2",
  "discovery": {
    "issuer": "http://localhost:28400/realms/lab",
    "authorizationEndpoint": "http://localhost:28400/realms/lab/protocol/openid-connect/auth",
    "tokenEndpoint": "http://keycloak:28400/realms/lab/protocol/openid-connect/token",
    "jwksUri": "...", "userinfoEndpoint": "...", "introspectionEndpoint": "...", "revocationEndpoint": "...",
    "endSessionEndpoint": "...", "deviceAuthorizationEndpoint": "...",
    "grantTypes": ["authorization_code", "client_credentials", "refresh_token", "urn:ietf:params:oauth:grant-type:device_code", "..."],
    "codeChallengeMethods": ["plain", "S256"], "escopos": ["openid", "profile", "..."], "documento": { /* JSON cru */ }
  },
  "realm": {
    "nome": "lab", "nomeExibicao": "Loja Lab", "loginComEmail": true, "registro": false,
    "forcaBruta": true, "falhasMaximas": 5, "politicaSenha": "length(10) and digits(1) and notUsername",
    "eventosLogin": true, "eventosAdmin": true, "sslExigido": "external",
    "accessTokenSegundos": 300, "sessaoOciosaSegundos": 1800, "remetenteEmail": "nao-responda@lab.local"
  },
  "contagens": { "clients": 11, "usuarios": 3, "grupos": 3 },
  "dependencias": [ { "nome": "LLDAP (LDAP)", "estado": "ATIVO", "detalhe": "ldap://lldap:3890" } ]
}
```
Realm ausente → `realm: null`, `contagens: null` (não é erro).

### `POST /v1/sistema/preparar` → `Resultado<Preparacao>`
Cria, de forma **idempotente**, tudo o que o lab usa (realm, scopes, clients, papéis, grupos, usuários,
usuários do LLDAP, federação, fluxo de step-up). O backend já roda isso na subida.
```jsonc
{ "passos": [ { "descricao": "Realm lab (Loja Lab)", "situacao": "JA_EXISTIA" } ] }
// situacao: "CRIADO" | "JA_EXISTIA" | "ATUALIZADO"
```

### `POST /v1/sistema/recriar` → `Resultado<Preparacao>`
Apaga o realm `lab` (`DELETE /admin/realms/lab`), os usuários e o grupo do lab no LLDAP e a caixa do
Mailpit; depois roda o preparar.

### `GET /v1/sistema/credenciais` → `Resultado<Credenciais>`
Somente para estudo.
```jsonc
{
  "enderecos": [ { "nome": "Console admin", "url": "http://localhost:28400/admin" } ],
  "usuarios": [ { "usuario": "ana", "senha": "senha-ana-123", "origem": "LOCAL", "grupo": "/gerencia" } ],
  "clients": [ { "clientId": "lab-bff", "tipo": "confidencial", "segredo": "lab-bff-segredo-de-estudo" } ],
  "admin": { "usuario": "admin", "senha": "admin-lab-senha" },
  "comandos": [ "docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:28400 --realm master --user admin --password admin-lab-senha" ]
}
```

---

## Clients — `/v1/clients`

`Cliente`:
```jsonc
{
  "id": "6f1c…", "clientId": "lab-bff", "nome": "BFF da loja", "descricao": "...",
  "publico": false, "fluxoPadrao": true, "fluxoDireto": false, "contasServico": false,
  "dispositivo": false, "tokenExchange": true, "pkce": "S256",
  "redirectUris": ["http://localhost:24400/v1/fluxos/callback"], "webOrigins": ["http://localhost:24400"],
  "postLogoutRedirectUris": ["http://localhost:24400/*"], "backchannelLogoutUrl": "http://backend:28280/v1/fluxos/backchannel-logout",
  "escoposPadrao": ["lab-api-audience", "profile", "..."], "escoposOpcionais": ["offline_access", "..."]
}
```

| Método | Caminho | Corpo | Retorno | CLI |
|---|---|---|---|---|
| GET | `/v1/clients` | — | `Resultado<Cliente[]>` (só `lab-*`; `escoposPadrao`/`escoposOpcionais` vêm `null`, só o detalhe os busca) | `kcadm.sh get clients -r lab` |
| GET | `/v1/clients/{clientId}` | — | `Resultado<Cliente>` | `kcadm.sh get clients -r lab -q clientId=…` |
| PUT | `/v1/clients/{clientId}/redirect-uris` | `{ "redirectUris": ["…"] }` | `Resultado<Cliente>` | `kcadm.sh update clients/{id} -r lab -b '…'` |
| GET | `/v1/clients/{clientId}/segredo` | — | `Resultado<Segredo>` | `kcadm.sh get clients/{id}/client-secret -r lab` |
| POST | `/v1/clients/{clientId}/segredo` | — (rotaciona) | `Resultado<Segredo>` | `kcadm.sh create clients/{id}/client-secret -r lab` |
| POST | `/v1/clients/{clientId}/segredo/restaurar` | — (volta ao segredo fixo do lab) | `Resultado<Segredo>` | `kcadm.sh update clients/{id} -r lab -s secret=…` |

`Segredo`: `{ "clientId": "lab-bff", "segredo": "…", "igualAoDoLab": false }`. Client público → 400.

---

## Fluxos — `/v1/fluxos` (Authorization Code + PKCE)

### `POST /v1/fluxos/codigo/iniciar` → `Resultado<InicioFluxo>`
Gera `code_verifier`, `code_challenge` (S256), `state` e `nonce`, guarda o estado (10 min) e monta a URL
de autorização (alvo `NAVEGADOR`).
```jsonc
// request
{ "client": "lab-spa", "escopo": "openid profile email", "acr": null, "prompt": "login" }
// client: "lab-spa" | "lab-bff"; acr: null | "senha" | "mfa"; prompt: null | "login" | "consent"
// dados
{
  "state": "k3J…", "client": "lab-spa", "urlAutorizacao": "http://localhost:28400/realms/lab/protocol/openid-connect/auth?…",
  "redirectUri": "http://localhost:24400/v1/fluxos/callback",
  "codeVerifier": "dBjftJeZ4CVP…", "codeChallenge": "E9Melhoa2Owv…", "metodoDesafio": "S256", "nonce": "n-0S6…"
}
```

### `GET /v1/fluxos/callback?code&state&iss&error&error_description` → `302`
Destino do Keycloak depois do login. Confere o `state`, troca o code
(`grant_type=authorization_code`, `code_verifier`, e `client_secret` só no `lab-bff`), guarda o resultado
e redireciona o navegador para `http://localhost:24400/fluxo-codigo?state=…`. Recarregar o callback com
o mesmo `state` troca o code de novo (o Keycloak responde `invalid_grant`). Chamado por XHR (sem
`text/html` no `Accept`) com `state` desconhecido → `400` com `ErroDto`.

### `GET /v1/fluxos/codigo/{state}` → `Resultado<ResultadoFluxo>`
As `chamadas` são a **linha do tempo** guardada: authorize (`NAVEGADOR`) → callback (`NAVEGADOR`) →
troca do code (`KEYCLOAK`).
```jsonc
{
  "state": "k3J…", "client": "lab-bff", "situacao": "CONCLUIDO",   // "AGUARDANDO" | "CONCLUIDO" | "ERRO"
  "tentativas": 1, "erro": null, "usuario": "ana",
  "tokens": { "accessToken": "eyJ…", "idToken": "eyJ…", "refreshToken": "eyJ…", "tipo": "Bearer",
              "expiraEmSegundos": 300, "refreshExpiraEmSegundos": 1800, "escopo": "openid profile email" },
  "claimsAccess": { /* payload decodificado */ }, "claimsId": { /* payload decodificado */ }
}
```

### `POST /v1/fluxos/codigo/{state}/repetir` → `Resultado<ResultadoFluxo>`
Envia o mesmo code de novo: o Keycloak recusa (`400 invalid_grant`, o code é de uso único).

### `POST /v1/fluxos/backchannel-logout` (form `logout_token`) → `200`
Chamado **pelo Keycloak** (canal de trás) quando uma sessão que passou pelo `lab-bff` termina. O backend
valida o JWT pela JWKS, guarda e publica no SSE de `/v1/eventos/backchannel/fluxo`.

---

## Tokens — `/v1/tokens`

| Método | Caminho | Corpo | Retorno | Endpoint no Keycloak |
|---|---|---|---|---|
| POST | `/v1/tokens/decodificar` | `{ "token": "eyJ…" }` | `Resultado<AnatomiaToken>` | `GET /realms/lab/protocol/openid-connect/certs` |
| POST | `/v1/tokens/introspectar` | `{ "token": "eyJ…" }` | `Resultado<Introspeccao>` | `POST …/token/introspect` (client `lab-api`) |
| POST | `/v1/tokens/userinfo` | `{ "token": "eyJ…" }` | `Resultado<RespostaHttp>` | `GET …/userinfo` |
| POST | `/v1/tokens/renovar` | `{ "refreshToken": "eyJ…", "client": "lab-bff" }` | `Resultado<TokensRenovados>` | `POST …/token` (`grant_type=refresh_token`) |
| POST | `/v1/tokens/revogar` | `{ "token": "eyJ…", "tipo": "access_token", "client": "lab-bff" }` | `Resultado<Revogacao>` | `POST …/revoke` |
| POST | `/v1/tokens/logout` | `{ "idToken": "eyJ…" }` | `Resultado<UrlNavegador>` | monta `GET …/logout?id_token_hint=…` |

```jsonc
// AnatomiaToken
{
  "cabecalho": { "alg": "RS256", "typ": "JWT", "kid": "Xc9…" }, "payload": { /* claims */ },
  "partes": { "cabecalho": "eyJhbGciOi…", "payload": "eyJleHAiOj…", "assinatura": "Kz1…" },
  "algoritmo": "RS256", "kid": "Xc9…", "tipo": "Bearer",
  "assinaturaValida": true, "motivo": "Assinatura RS256 conferida com a chave Xc9… da JWKS",
  "chave": { "kid": "Xc9…", "kty": "RSA", "alg": "RS256", "use": "sig", "modulo": "u1SU1LfVLPHCozMxH2Mo…" },
  "emitidoEm": "2026-12-12T15:00:00Z", "expiraEm": "2026-12-12T15:05:00Z", "segundosRestantes": 287
}
// Introspeccao
{ "ativo": false, "resposta": { "active": false } }
// RespostaHttp (userinfo): status repassado, não vira erro
{ "status": 200, "corpo": { "sub": "…", "preferred_username": "ana" } }
// TokensRenovados
{ "tokens": { /* como em ResultadoFluxo */ }, "claimsAccess": { }, "claimsAnteriores": null }
// Revogacao
{ "revogado": true, "tipo": "access_token" }
// UrlNavegador
{ "url": "http://localhost:28400/realms/lab/protocol/openid-connect/logout?id_token_hint=…&post_logout_redirect_uri=…" }
```
`client` de renovar/revogar: `lab-spa` ou `lab-dispositivo` (públicos, sem segredo) ou `lab-bff` (com segredo). O refresh token
só vale para o client que o recebeu.

---

## Serviços — `/v1/servicos`

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| POST | `/v1/servicos/token` | — | `Resultado<TokenServico>` (`grant_type=client_credentials`, `lab-servico`) |
| POST | `/v1/servicos/chamar` | `{ "metodo": "GET", "recurso": "pedidos", "token": "eyJ…" \| null }` | `Resultado<ChamadaApi>` |
| GET | `/v1/servicos/audiencia` | — | `Resultado<Audiencia>` |
| PUT | `/v1/servicos/audiencia` | `{ "ligada": false }` | `Resultado<Audiencia>` (remove/recria o mapper do scope `lab-api-audience`) |
| POST | `/v1/servicos/troca` | `{ "subjectToken": "eyJ…", "audiencia": "lab-api" }` | `Resultado<TokenTrocado>` (Standard Token Exchange, pedido pelo `lab-bff`) |

```jsonc
// TokenServico
{ "accessToken": "eyJ…", "expiraEmSegundos": 300, "audiencia": ["lab-api"], "emitidoPara": "lab-servico",
  "papeisRealm": [], "papeisApi": ["pedidos:ler"], "claims": { } }
// ChamadaApi: o status da API protegida é repassado em dados (401/403 não viram erro do lab)
{ "metodo": "POST", "recurso": "pedidos", "status": 403, "corpo": null, "wwwAuthenticate": null }
// Audiencia
{ "ligada": true, "scope": "lab-api-audience", "mapper": "lab-api-audience-mapper" }
// TokenTrocado
{ "accessToken": "eyJ…", "audiencia": ["lab-api"], "emitidoPara": "lab-bff", "claims": { }, "tipoEmitido": "urn:ietf:params:oauth:token-type:access_token" }
```
`recurso`: `eu` (GET), `pedidos` (GET/POST), `relatorios` (GET). O POST manda
`{ "produto": "Teclado mecânico", "quantidade": 1 }`.

Troca de token: o `subject_token` precisa ter sido emitido para o `lab-bff` (ou tê-lo no `aud`); um token
do `lab-servico` é recusado com `403` (`access_denied`). `audience` só **restringe** o `aud`: pedir uma
audiência que o token não tem → `400 invalid_request` ("Requested audience not available").

## API protegida — `/v1/protegido` (quarkus-oidc, `application-type=service`)

Só esta rota exige `Authorization: Bearer <access token do realm lab>` com `aud` contendo `lab-api`. As
respostas **não** usam o envelope: são a "API da loja" vista por qualquer cliente.

| Método | Caminho | Papéis aceitos | Retorno |
|---|---|---|---|
| GET | `/v1/protegido/eu` | qualquer token válido | `{ "usuario", "papeis", "audiencia", "emitidoPara", "issuer", "expiraEm", "claims" }` |
| GET | `/v1/protegido/pedidos` | `cliente`, `vendedor`, `gerente` ou `pedidos:ler` | `{ "quem": "carla", "pedidos": [ { "id": 1, "cliente": "…", "total": 199.9, "situacao": "PAGO" } ] }` |
| POST | `/v1/protegido/pedidos` | `vendedor` (ou `gerente`, composto) ou `pedidos:escrever` | corpo `{ "produto", "quantidade" }` (opcional) → `201 { "id": 4, "produto": "…", "quantidade": 1, "criadoPor": "bruno" }` |
| GET | `/v1/protegido/relatorios` | `gerente` ou `relatorios:ver` | `{ "quem": "ana", "vendasMes": 12890.5, "ticketMedio": 214.8 }` |

Sem token ou token inválido/expirado/com `aud` errado → `401`; token válido sem papel → `403`.

---

## Dispositivo — `/v1/dispositivo` (Device Authorization Grant)

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| POST | `/v1/dispositivo/iniciar` | `{ "escopo": "openid profile" }` (opcional) | `Resultado<InicioDispositivo>` (`POST …/auth/device`) |
| POST | `/v1/dispositivo/{id}/consultar` | — | `Resultado<ConsultaDispositivo>` (`POST …/token`, `grant_type=urn:ietf:params:oauth:grant-type:device_code`) |

```jsonc
// InicioDispositivo (o device_code fica no backend)
{ "id": "a1b2…", "userCode": "WDJB-MJHT", "verificationUri": "http://localhost:28400/realms/lab/device",
  "verificationUriComplete": "http://localhost:28400/realms/lab/device?user_code=WDJB-MJHT",
  "expiraEmSegundos": 600, "intervaloSegundos": 5 }
// ConsultaDispositivo
{ "situacao": "PENDENTE", "erro": "authorization_pending", "descricao": "…", "tentativas": 3,
  "intervaloSegundos": 5, "usuario": null, "tokens": null, "claimsAccess": null }
// situacao: "PENDENTE" | "DEVAGAR" (slow_down) | "CONCLUIDO" | "EXPIRADO" | "NEGADO"
```
`id` desconhecido → 404.

---

## Usuários, grupos e papéis — `/v1/usuarios`

`Usuario`:
```jsonc
{ "id": "…", "usuario": "carla", "email": "carla@lab.local", "emailVerificado": true, "ativo": true,
  "nome": "Carla Cliente", "origem": "LOCAL", "federacao": null, "grupos": ["/clientes"],
  "papeisRealm": [], "atributos": { "departamento": ["compras"] }, "acoesRequeridas": [] }
// origem: "LOCAL" | "LDAP" (federationLink preenchido)
```

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/usuarios` | — | `Resultado<Usuario[]>` (com federação, listar também importa do LDAP: ver Federação) |
| POST | `/v1/usuarios` | `{ "usuario", "email", "senha", "grupo": "/clientes" }` | `Resultado<Usuario>` |
| DELETE | `/v1/usuarios/{id}` | — | `Resultado<Remocao>` |
| GET | `/v1/usuarios/grupos` | — | `Resultado<Grupo[]>` `{ id, nome, caminho, papeisRealm[] }` |
| GET | `/v1/usuarios/papeis` | — | `Resultado<Papel[]>` `{ nome, descricao, composto, compostos[] }` |
| PUT | `/v1/usuarios/{id}/grupos/{grupoId}` | — | `Resultado<Usuario>` |
| DELETE | `/v1/usuarios/{id}/grupos/{grupoId}` | — | `Resultado<Usuario>` |
| POST | `/v1/usuarios/{id}/papeis` | `{ "papel": "gerente" }` | `Resultado<Usuario>` |
| DELETE | `/v1/usuarios/{id}/papeis/{papel}` | — | `Resultado<Usuario>` |
| PUT | `/v1/usuarios/{id}/atributos` | `{ "departamento": "compras" }` | `Resultado<Usuario>` |
| GET | `/v1/usuarios/{id}/token-exemplo` | `?client=lab-bff` | `Resultado<TokenExemplo>` (`generate-example-access-token`) |
| GET | `/v1/usuarios/mapper-departamento` | — | `Resultado<MapperDepartamento>` |
| PUT | `/v1/usuarios/mapper-departamento` | `{ "ligado": true }` | `Resultado<MapperDepartamento>` |

```jsonc
// TokenExemplo (o mesmo que o "Evaluate" do console admin: o token que SERIA emitido agora)
{ "usuario": "carla", "client": "lab-bff", "papeisRealm": ["cliente", "default-roles-lab", "..."],
  "papeisApi": [], "audiencia": ["lab-api"], "departamento": null, "claims": { } }
// MapperDepartamento
{ "ligado": true, "scope": "lab-api-audience", "claim": "departamento" }
```

---

## Federação LDAP — `/v1/federacao`

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/federacao/provedor` | — | `Resultado<ProvedorLdap>` |
| GET | `/v1/federacao/ldap` | `?uid=diego` (opcional) | `Resultado<EntradaLdap[]>` (alvo `LDAP`: `BIND` + `SEARCH`) |
| GET | `/v1/federacao/usuarios` | — | `Resultado<UsuariosFederados>` |
| POST | `/v1/federacao/sincronizar` | `{ "tipo": "COMPLETA" }` | `Resultado<Sincronizacao>` |
| POST | `/v1/federacao/senha` | `{ "usuario": "diego", "novaSenha": "…" }` | `Resultado<Usuario>`; em `READ_ONLY` → 400 do Keycloak |
| DELETE | `/v1/federacao/importados` | — | `Resultado<Remocao[]>`: apaga as cópias locais dos usuários do LDAP (o diretório não muda) |

**Importação sob demanda.** Com federação, `GET /admin/realms/lab/users` (listar ou buscar, inclusive
com `q=`) consulta o LDAP e **importa** quem ainda não estava no banco. Só `GET …/users/count` conta o
banco local sem importar ninguém: é o que `/v1/federacao/usuarios` usa para separar `noKeycloak` de
`soNoLdap`. Por isso abrir a tela Usuários antes da Federação já traz `diego` e `elisa`; para repetir o
roteiro do zero, use `DELETE /v1/federacao/importados`.

```jsonc
// ProvedorLdap
{ "id": "…", "nome": "lab-lldap", "fornecedor": "other", "url": "ldap://lldap:3890",
  "usersDn": "ou=people,dc=lab,dc=local", "bindDn": "uid=admin,ou=people,dc=lab,dc=local",
  "filtroUsuarios": "(!(uid=admin))", "modoEdicao": "READ_ONLY", "importar": true,
  "mappers": [ { "nome": "grupos-ldap", "tipo": "group-ldap-mapper" } ] }
// EntradaLdap
{ "dn": "uid=diego,ou=people,dc=lab,dc=local", "uid": "diego", "nome": "Diego Diretório",
  "email": "diego@lab.local", "grupos": ["cn=lab-ldap-vendas,ou=groups,dc=lab,dc=local"] }
// UsuariosFederados: quem do LDAP já foi importado para o banco do Keycloak
{ "noKeycloak": [ { "usuario": "diego", "id": "…", "federacao": "…", "criadoEm": "…" } ],
  "soNoLdap": ["elisa"] }
// Sincronizacao (tipo: "COMPLETA" | "ALTERADOS")
{ "tipo": "COMPLETA", "adicionados": 2, "atualizados": 0, "removidos": 0, "falhas": 0, "status": "2 imported users, 0 updated users" }
```

---

## Autenticação forte — `/v1/autenticacao`

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| POST | `/v1/autenticacao/acoes-email` | `{ "usuario": "carla", "acoes": ["UPDATE_PASSWORD"], "validadeSegundos": 600 }` | `Resultado<EnvioEmail>` |
| GET | `/v1/autenticacao/emails` | `?para=carla@lab.local` (opcional) | `Resultado<EmailResumo[]>` (alvo `MAILPIT`) |
| GET | `/v1/autenticacao/emails/{id}` | — | `Resultado<Email>` |
| DELETE | `/v1/autenticacao/emails` | — | `Resultado<Remocao>` |
| GET | `/v1/autenticacao/forca-bruta/{usuario}` | — | `Resultado<ForcaBruta>` |
| DELETE | `/v1/autenticacao/forca-bruta/{usuario}` | — | `Resultado<ForcaBruta>` (desbloqueia) |
| GET | `/v1/autenticacao/acoes-requeridas` | — | `Resultado<AcaoRequerida[]>` |
| PUT | `/v1/autenticacao/acoes-requeridas/{alias}` | `{ "habilitada": true, "padrao": false }` | `Resultado<AcaoRequerida>` |
| GET | `/v1/autenticacao/usuarios/{usuario}` | — | `Resultado<SegurancaUsuario>` (credenciais + ações pendentes) |
| PUT | `/v1/autenticacao/usuarios/{usuario}/acoes` | `{ "acoes": ["CONFIGURE_TOTP"] }` | `Resultado<SegurancaUsuario>` |
| DELETE | `/v1/autenticacao/usuarios/{usuario}/credenciais/{id}` | — | `Resultado<SegurancaUsuario>` |
| GET | `/v1/autenticacao/step-up` | — | `Resultado<FluxoStepUp>` |

```jsonc
// EnvioEmail: o backend envia e lê a mensagem que chegou ao Mailpit
{ "usuario": "carla", "email": "carla@lab.local", "acoes": ["UPDATE_PASSWORD"], "mensagem": { /* EmailResumo */ },
  "link": "http://localhost:28400/realms/lab/login-actions/action-token?key=eyJ…" }
// EmailResumo
{ "id": "Fz3…", "de": "nao-responda@lab.local", "para": ["carla@lab.local"], "assunto": "Atualize sua conta", "criadoEm": "…", "trecho": "…" }
// Email = EmailResumo + { "texto": "…", "links": ["http://localhost:28400/…"] }
// ForcaBruta
{ "usuario": "carla", "bloqueado": true, "falhas": 5, "ultimaFalha": "…", "ultimoIp": "172.20.0.1" }
// AcaoRequerida
{ "alias": "CONFIGURE_TOTP", "nome": "Configure OTP", "habilitada": true, "padrao": false, "prioridade": 10 }
// SegurancaUsuario
{ "usuario": "carla", "id": "…", "acoesRequeridas": ["CONFIGURE_TOTP"],
  "credenciais": [ { "id": "…", "tipo": "otp", "rotulo": "Google Authenticator", "criadaEm": "…" } ] }
// FluxoStepUp
{ "alias": "lab-navegador-step-up", "usadoPor": ["lab-bff"], "mapaAcr": { "senha": 1, "mfa": 2 },
  "execucoes": [ { "nivel": 0, "nome": "Cookie", "provedor": "auth-cookie", "requisito": "ALTERNATIVE" } ] }
```

---

## Sessões e eventos — `/v1/eventos`

| Método | Caminho | Corpo | Retorno |
|---|---|---|---|
| GET | `/v1/eventos/login` | `?tipo=LOGIN&usuario=ana&max=50` | `Resultado<EventoLogin[]>` |
| GET | `/v1/eventos/admin` | `?max=50` | `Resultado<EventoAdmin[]>` |
| GET | `/v1/eventos/sessoes` | — | `Resultado<Sessao[]>` (sessões dos clients `lab-*`) |
| DELETE | `/v1/eventos/sessoes/{id}` | — | `Resultado<Remocao>` |
| POST | `/v1/eventos/usuarios/{usuario}/logout` | — | `Resultado<Remocao>` |
| GET | `/v1/eventos/backchannel` | — | `Resultado<LogoutRecebido[]>` |
| DELETE | `/v1/eventos/backchannel` | — | `Resultado<Remocao>` |
| GET | `/v1/eventos/backchannel/fluxo` | — | `text/event-stream` de `LogoutRecebido` |

```jsonc
// EventoLogin
{ "hora": "…", "tipo": "LOGIN", "usuario": "ana", "client": "lab-bff", "ip": "172.20.0.1", "sessao": "…", "erro": null,
  "detalhes": { "auth_method": "openid-connect", "redirect_uri": "…" } }
// EventoAdmin
{ "hora": "…", "operacao": "UPDATE", "recurso": "CLIENT", "caminho": "clients/6f1c…", "autor": "admin", "ip": "…", "representacao": "{…}", "erro": null }
// Sessao
{ "id": "…", "usuario": "ana", "ip": "…", "inicio": "…", "ultimoAcesso": "…", "clients": ["lab-bff"] }
// LogoutRecebido (também é o formato de cada evento do SSE)
{ "id": 3, "recebidoEm": "…", "sid": "…", "sub": "…", "usuario": "ana", "issuer": "http://localhost:28400/realms/lab",
  "audiencia": ["lab-bff"], "eventos": { "http://schemas.openid.net/event/backchannel-logout": {} },
  "assinaturaValida": true, "valido": true, "motivo": "Válido: assinatura conferida na JWKS (kid …), iss, aud, events e sid conferem",
  "kid": "…", "cabecalho": { }, "payload": { },
  "chamada": { /* Chamada com alvo KEYCLOAK, metodo EVENTO */ } }
```

---

## Console — `/v1/console`

### `POST /v1/console` → `Resultado<Console>`
Qualquer chamada a `/admin/...` ou `/realms/...`, com o token do admin (padrão) ou com um token colado. Erros
do Keycloak voltam em `dados` (não viram erro do lab).
```jsonc
// request
{ "metodo": "GET", "caminho": "/admin/realms/lab/users?search=a", "corpo": null, "formato": "JSON", "token": null }
// metodo: GET | POST | PUT | DELETE; formato: "JSON" | "FORM" (para os endpoints de protocolo)
// dados
{ "status": 200, "resposta": [ /* JSON ou texto */ ], "erro": null }
```
Bloqueados (400, com a alternativa): `DELETE /admin/realms/{realm}` (use **Recriar**), qualquer escrita em
`/admin/realms/master/**`, `POST /admin/realms` e `/admin/realms/lab/partial-import`. Caminhos fora de
`/admin/` e `/realms/` → 400.
