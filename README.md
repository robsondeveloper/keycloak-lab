# Keycloak Lab

Laboratório didático para aprender **[Keycloak](https://www.keycloak.org/)** na prática: um sistema web em
que cada tela exercita um recurso de identidade e acesso (OAuth 2.0, OpenID Connect, federação LDAP, MFA,
sessões) e **mostra as chamadas exatas** que o backend fez: ao protocolo OIDC
(`/realms/lab/protocol/openid-connect/*`), à Admin REST API (`/admin/realms/lab/...`), ao LDAP, ao Mailpit e
à própria API protegida, com o `curl`, `kcadm.sh` ou `ldapsearch` equivalente, quem fez a chamada e quanto
tempo levou.

| Camada | Tecnologia |
|---|---|
| Identidade e acesso | Keycloak 26.8.2 (`quay.io/keycloak/keycloak:26.8.2`), modo produção (`start`) |
| Banco do Keycloak | PostgreSQL 18 (`postgres:18.7-alpine`) |
| Diretório LDAP | LLDAP 0.6.4 (`lldap/lldap:v0.6.4-alpine`), alvo da federação |
| SMTP de estudo | Mailpit 1.35 (`axllent/mailpit:v1.35.0`), captura os e-mails de verificação e redefinição |
| Backend | Java 25 + Quarkus 4.0.2 (Keycloak chamado com o `HttpClient` do JDK, sem `keycloak-admin-client`; API protegida com `quarkus-oidc`) |
| Frontend | Angular 22 (standalone, signals, zoneless, Signal Forms) servido por nginx |
| Infra | Docker Compose |

## O que é o Keycloak?

O Keycloak é um servidor de **identidade e acesso** de código aberto (licença Apache 2.0), criado pela Red
Hat e hoje projeto da CNCF (*incubating*). Ele implementa OpenID Connect, OAuth 2.0 e SAML 2.0. As
aplicações deixam de guardar senhas e passam a confiar em **tokens assinados** emitidos por ele. Faz SSO,
MFA, federação com LDAP/AD, login social e *brokering* entre provedores. Curiosidade: desde a versão 17 o
próprio Keycloak roda sobre **Quarkus**, a mesma base do backend deste lab.

Ideias centrais que o laboratório explora:

- **Realm** → um espaço isolado de usuários, clients, papéis e configurações. O realm `master` só
  administra; tudo do lab fica no realm `lab`.
- **Client** → uma aplicação que confia no Keycloak. Pode ser **público** (SPA, celular, TV: sem segredo,
  protegido por PKCE) ou **confidencial** (BFF, serviço: com segredo).
- **Fluxos OAuth 2.0/OIDC** → *authorization code + PKCE* (pessoas no navegador), *client credentials*
  (serviço a serviço), *device grant* (TV, CLI) e *token exchange*. O ROPC (a aplicação recebe a senha) é
  desaconselhado e fica desligado.
- **Três tokens** → o *access token* chama APIs; o *ID token* diz quem logou; o *refresh token* renova os
  outros. São JWT assinados e conferidos pela chave pública (JWKS), sem consultar o servidor.
- **Papéis e grupos** viram *claims* no token (`realm_access.roles`, `resource_access`), e a API decide
  com base neles: 401 quando não sabe quem é, 403 quando sabe mas não pode.
- **Federação** → os usuários podem continuar no LDAP corporativo, com o Keycloak à frente conferindo a
  senha no diretório.
- **Autenticação forte e auditoria** → required actions por e-mail, OTP, passkeys, proteção contra força
  bruta, step-up por nível de autenticação (ACR), eventos de login e de administração, backchannel logout.

## Estrutura

```
keycloak-lab/
├── backend/               # Quarkus 4 (Java 25): API didática, BFF dos fluxos e API protegida /v1/protegido/*
├── frontend/              # Angular 22
├── e2e/                   # Playwright: critérios de aceite pela interface e axe com contraste
├── keycloak/keycloak.env  # configuração comentada do Keycloak (banco, hostname v2, health, admin inicial)
├── ldap/lldap.env         # configuração comentada do LLDAP (base DN, senha do admin, segredos)
├── docs/API.md            # contrato da API REST
└── docker-compose.yml
```

## Como rodar

Pré-requisito: Docker com Compose (reserve ~1,5 GB de RAM). Não é preciso ter Java, Maven ou Node
instalados: o build acontece dentro dos containers.

```bash
docker compose up -d --build
```

| Serviço | Endereço | Porta padrão evitada |
|---|---|---|
| Frontend | http://localhost:24400 | 4200 |
| Backend (API) | http://localhost:28280/v1 | 8080 |
| Swagger UI | http://localhost:28280/q/swagger-ui | — |
| Health check | http://localhost:28280/q/health | — |
| Keycloak (protocolo e console admin) | http://localhost:28400 — console em http://localhost:28400/admin | 8080 |
| Mailpit (caixa de e-mail) | http://localhost:28025 | 8025 |
| LLDAP (interface web) | http://localhost:27170 | 17170 |
| LLDAP (LDAP) | `ldap://localhost:23890` | 389 / 3890 |
| PostgreSQL | `localhost:25433` (banco `keycloak`) | 5432 |

As portas são publicadas apenas em `127.0.0.1`, ou seja, só esta máquina acessa. A interface de
gerenciamento do Keycloak (porta 9000, com `/health` e `/metrics`) não é publicada: só o healthcheck do
compose a usa. Containers e volumes usam o prefixo `keycloak-lab`.

### O que acontece na primeira subida

O Keycloak roda em **modo produção** (`start`, não `start-dev`): banco PostgreSQL, hostname fixo e cache de
produção. Sem `--optimized`, a primeira subida faz o *build* interno do servidor e leva de 1 a 2 minutos
(o healthcheck tem `start_period` de 90 s). O admin temporário `admin` do realm `master` é criado pelas
variáveis `KC_BOOTSTRAP_ADMIN_*`.

Quando o Keycloak fica saudável, o backend sobe e **prepara o lab** (idempotente: o botão **Preparar** da
tela inicial refaz, e na segunda vez todos os passos dizem `já existia`):

1. realm `lab` ("Loja Lab"): login por e-mail, força bruta (5 falhas), política de senha, SMTP apontando
   para o Mailpit, eventos de login e de admin ligados;
2. remove o mapper *audience resolve* do scope `roles` (para o `aud` mostrar só quem foi pedido) e cria o
   scope `lab-api-audience`, que coloca `lab-api` no `aud`;
3. atributo `departamento` no *user profile* e o fluxo de autenticação `lab-navegador-step-up`;
4. os clients `lab-spa`, `lab-bff`, `lab-servico`, `lab-dispositivo` e `lab-api`, papéis, grupos e os
   usuários `ana`, `bruno` e `carla`;
5. no LLDAP (pela API GraphQL), os usuários `diego` e `elisa` e o grupo `lab-ldap-vendas`; no Keycloak, a
   federação LDAP `lab-lldap` em modo `READ_ONLY`, com mapper de grupos.

Se algo for alterado nos roteiros (um segredo rotacionado, um redirect URI apagado), **Preparar** corrige a
deriva e devolve o objeto ao padrão. **Recriar do zero** apaga o realm, os usuários do LLDAP e a caixa do
Mailpit e prepara tudo de novo.

| Usuário | Senha | Origem | Grupo / papel |
|---|---|---|---|
| `ana` | `senha-ana-123` | local | `/gerencia` → `gerente` (inclui `vendedor`) |
| `bruno` | `senha-bruno-123` | local | `/vendas` → `vendedor` |
| `carla` | `senha-carla-123` | local | `/clientes` → `cliente` |
| `diego` | `senha-diego-123` | LDAP | `lab-ldap-vendas` (grupo do diretório) |
| `elisa` | `senha-elisa-123` | LDAP | — |
| `admin` (realm `master`) | `admin-lab-senha` | bootstrap | administra o servidor |

A tela inicial e `GET /v1/sistema/credenciais` mostram também os segredos dos clients confidenciais.

### CLI `kcadm.sh`

O `kcadm.sh` vem dentro da imagem do Keycloak e fala com a mesma Admin REST API que o lab usa:

```bash
docker exec -it keycloak-lab-keycloak bash
cd /opt/keycloak/bin
./kcadm.sh config credentials --server http://localhost:28400 --realm master --user admin   # senha: admin-lab-senha
./kcadm.sh get realms/lab --fields realm,displayName,bruteForceProtected
./kcadm.sh get clients -r lab -q clientId=lab-bff
./kcadm.sh get users -r lab -q search=a
./kcadm.sh add-roles -r lab --uusername carla --rolename vendedor
./kcadm.sh get events -r lab -q type=LOGIN
```

Qualquer comando que aparece no terminal da aplicação pode ser repetido ali (o botão **copiar** de cada
chamada copia a linha). Os endpoints de protocolo funcionam com `curl` direto do host:

```bash
curl -s http://localhost:28400/realms/lab/.well-known/openid-configuration
curl -s -X POST http://localhost:28400/realms/lab/protocol/openid-connect/token \
  -d grant_type=client_credentials -d client_id=lab-servico -d client_secret=lab-servico-segredo-de-estudo
ldapsearch -H ldap://localhost:23890 -D "uid=admin,ou=people,dc=lab,dc=local" -w lldap-admin-senha \
  -b "ou=people,dc=lab,dc=local" "(uid=diego)"
curl -s http://localhost:28025/api/v1/messages
```

### Parar

```bash
docker compose down        # para os containers e mantém os dados (Postgres e LLDAP): tudo volta igual
docker compose down -v     # para e apaga tudo; na próxima subida o backend recria o lab pelo preparar
```

## Roteiro de estudo

Cada tela tem um roteiro **Experimente**, uma seção **Conceito** com a teoria e o painel **Terminal** com
tudo o que o backend enviou ao Keycloak, ao LDAP, ao Mailpit e à API protegida (com os tokens e segredos
mascarados: `eyJh••••`). Os tokens do último login ficam guardados para as telas seguintes analisarem.

| # | Módulo | Recurso | Cenário | Operações principais |
|---|---|---|---|---|
| 1 | Início e visão geral | `.well-known/openid-configuration` | Estado do Keycloak, realm `lab`, discovery, credenciais | discovery, `admin/serverinfo`, `admin/realms/lab` |
| 2 | Realms e clients | `admin/realms/lab/clients` | Público × confidencial lado a lado, rotação de segredo, redirect URIs | `clients`, `client-secret` (GET/POST), `PUT clients/{id}` |
| 3 | Authorization Code + PKCE | `openid-connect/auth` | Login real de `ana` com `lab-spa` ou `lab-bff`, linha do tempo, code de uso único, state adulterado | `auth` (navegador), callback, `token` (`authorization_code` + `code_verifier`) |
| 4 | Anatomia dos tokens | `openid-connect/certs` | Assinatura pela JWKS, payload adulterado, introspecção, renovação, revogação, logout | `certs`, `token/introspect`, `userinfo`, `token` (`refresh_token`), `revoke`, `logout` |
| 5 | Serviço a serviço | `grant_type=client_credentials` | Matriz 401/403/200 da API protegida, audience mapper, token exchange | `token` (`client_credentials`, `token-exchange`), `/v1/protegido/*` |
| 6 | Device Authorization Grant | `openid-connect/auth/device` | Uma "TV" pede login; `bruno` aprova em outra aba; `slow_down` | `auth/device`, polling `token` (`device_code`) |
| 7 | Usuários, grupos e papéis | `admin/realms/lab/users` | Grupos, papel composto, mapper de atributo e o token de exemplo | `users`, `groups`, `role-mappings`, `generate-example-access-token`, `protocol-mappers` |
| 8 | Federação LDAP | `ou=people,dc=lab,dc=local` | `diego` no diretório, sincronização, login, troca de senha recusada | LDAP `BIND`/`SEARCH`, `components`, `user-storage/{id}/sync`, `users/count` |
| 9 | Autenticação forte | `execute-actions-email` | E-mail de ação no Mailpit, OTP, passkey, força bruta, step-up por ACR | `execute-actions-email`, Mailpit API, `attack-detection`, `required-actions`, `flows` |
| 10 | Sessões e eventos | `admin/realms/lab/events` | Sessões SSO, derrubar sessão, backchannel logout ao vivo (SSE), eventos | `user-sessions`, `sessions/{id}`, `users/{id}/logout`, `events`, `admin-events` |
| 11 | Console da Admin API | `/admin/realms/lab/*` | Qualquer chamada com o token do admin ou um token colado | qualquer caminho em `/admin/` ou `/realms/` |

Objetos criados pelo lab:

| Objeto | Para quê |
|---|---|
| Realm `lab` | Tudo do laboratório (o `master` só administra) |
| Clients `lab-spa`, `lab-bff`, `lab-servico`, `lab-dispositivo`, `lab-api` | Um por tipo de aplicação e fluxo; `lab-api` é a audiência da API protegida |
| Client scope `lab-api-audience` | Coloca `lab-api` no `aud` (e recebe o mapper `departamento` do módulo 7) |
| Papéis `cliente`, `vendedor`, `gerente` (composto) + client roles `pedidos:ler`, `pedidos:escrever`, `relatorios:ver` | RBAC da loja |
| Grupos `/clientes`, `/vendas`, `/gerencia` | Herança de papéis |
| Usuários `ana`, `bruno`, `carla` (locais) e `diego`, `elisa` (LDAP) | Personas dos roteiros |
| Federação LDAP `lab-lldap` + mapper de grupos `grupos-ldap` | Módulo 8 |
| Fluxo `lab-navegador-step-up` (ligado ao `lab-bff`) | Step-up por ACR (módulo 9): `senha` = nível 1, `mfa` = nível 2 |

Sugestões para observar:

- **Discovery**: o `issuer` e o `authorization_endpoint` usam `localhost:28400` (o navegador precisa chegar
  lá); os endpoints de canal de trás lidos pelo backend usam `keycloak:28400`.
- **Fluxo de código**: na linha do tempo, o `code` aparece no canal da frente (navegador), mas os tokens só
  no canal de trás. Com `lab-bff` o terminal mostra `client_secret=lab-••••`; com `lab-spa`, não.
- **Tokens**: compare `aud` e `azp` do access token e do ID token. Adultere o payload: a assinatura falha e
  a introspecção responde `active: false`. Revogue um token válido: a assinatura continua válida, mas a
  introspecção muda.
- **Serviço a serviço**: com o audience mapper desligado, um token novo do `lab-servico` tem assinatura
  válida e mesmo assim recebe 401 da API, porque o `aud` não traz `lab-api`.
- **Usuários**: mude o grupo da `carla` e gere o token de exemplo de novo; um token já emitido continua com
  os papéis antigos até expirar.
- **Federação**: a cópia local do `diego` tem `federationLink` e não tem senha. Listar usuários (no lab ou
  no console admin) também importa do LDAP; use **Apagar cópias locais** para repetir o roteiro.
- **E-mail**: o link do Mailpit aponta para `http://localhost:28400/realms/lab/login-actions/action-token?key=…`;
  a `key` é um JWT de uso único.
- **Backchannel**: derrube uma sessão que passou pelo `lab-bff` e o `logout_token` validado aparece na
  tela de eventos na hora (o backend publica por Server-Sent Events).

### Exercícios propostos

1. **SAML**: crie um client SAML, baixe o descritor (`/realms/lab/protocol/saml/descriptor`) e compare os
   metadados com o discovery OIDC.
2. **Tema de login**: monte um volume em `/opt/keycloak/themes/lab` e personalize a tela de login com a
   paleta do lab.
3. **SCIM**: habilite o SCIM (suportado na 26.8) e provisione um usuário por ele.
4. **Client policies**: crie uma política que exija PKCE `S256` para todo client novo e tente criar um
   client sem PKCE.
5. **Offline tokens**: peça `scope=offline_access`, derrube a sessão e mostre que o refresh offline continua
   valendo até ser revogado.
6. **Login social de teste**: crie um realm `parceiro`, configure-o como *Identity Provider* OIDC do realm
   `lab` e faça login "com o parceiro".

## Desenvolvimento local (sem Docker para as aplicações)

Suba só a infraestrutura e rode backend e frontend na máquina:

```bash
docker compose up -d keycloak postgres mailpit lldap
```

**Backend** (JDK 25):

```bash
cd backend
./mvnw quarkus:dev        # http://localhost:28280 — usa Keycloak em localhost:28400, LDAP em localhost:23890,
                          # LLDAP em localhost:27170 e Mailpit em localhost:28025
```

Em `quarkus:dev` o backend roda fora da rede do Docker: o Keycloak não alcança
`http://backend:28280/v1/fluxos/backchannel-logout`, então o backchannel logout do módulo 10 não chega
(o resto funciona). Para ele, use o backend do compose.

> O Quarkus 4.0.2 vem do Maven Central. Se o seu `~/.m2/settings.xml` redireciona tudo para um
> repositório corporativo que ainda não tem essa versão, o build local falha: nesse caso use o build via
> Docker (`docker compose build backend`) ou peça a inclusão do Quarkus 4 no repositório.

**Testes** do backend (`@QuarkusTest` + RestAssured, sem mocks, contra o Keycloak, o LLDAP e o Mailpit
reais do compose; o Dev Services do Keycloak fica desligado porque o lab precisa de LDAP e Mailpit). Os
testes criam objetos com prefixo `teste-` e os removem: os tokens de usuário saem de um client temporário
`teste-ropc`, o único com ROPC ligado, apagado ao fim.

```bash
docker compose up -d --build     # o backend do compose prepara o realm
docker run --rm --network keycloak-lab_default -v "$PWD/backend:/src:ro" \
  -e KEYCLOAK_URL=http://keycloak:28400 -e QUARKUS_OIDC_AUTH_SERVER_URL=http://keycloak:28400/realms/lab \
  -e LAB_LDAP_URL=ldap://lldap:3890 -e LAB_LLDAP_URL=http://lldap:17170 -e LAB_MAILPIT_URL=http://mailpit:28025 \
  -e LAB_INICIALIZAR=false \
  maven:3.9-eclipse-temurin-25 sh -c 'cp -r /src /work && cd /work && mvn -B test -Dkeycloak.url.teste=http://keycloak:28400'
```

Com JDK 25 na máquina, basta `cd backend && ./mvnw test` (o padrão já aponta para `localhost`).

**Frontend** (Node 22.22+ ou 24.15+):

```bash
cd frontend
npm install
npm start                 # http://localhost:24401 — /v1 é encaminhado para localhost:28280
npm test                  # Vitest
```

Os testes do frontend incluem `acessibilidade.spec.ts`: o app inteiro (navegação, página e terminal) é
renderizado em cada uma das 11 rotas, e nos estados com dados (resultado do fluxo, token decodificado), e o
**axe-core** confere as regras WCAG 2.0/2.1/2.2 A e AA. As respostas vêm de
`src/app/testes/respostas-api.ts`, gravado a partir do backend real e tipado com `modelos.ts`. Se o contrato
mudar, o teste nem compila. O contraste fica de fora (o jsdom não calcula cores) e foi conferido nas cores do tema.

Sem Node instalado, o mesmo pelo container:
`docker run --rm -v "$PWD/frontend":/app -w /app node:24-alpine sh -c 'npm ci && npx ng test --watch=false'`.

**Testes de ponta a ponta** (Playwright, com o lab inteiro no ar). Eles conferem pela interface, num
Chromium de verdade, os critérios de aceite do lab. Cada um é um teste independente:

- o fluxo de código pela tela de login real, com a linha do tempo;
- a anatomia (assinatura pela JWKS e payload adulterado);
- a matriz 401/403/200 da API protegida;
- o device flow aprovado em outra aba, com `slow_down`;
- o login do `diego` depois da sincronização;
- o link do e-mail no Mailpit;
- o backchannel logout ao vivo;
- o step-up por `acr`.

Também passam o **axe-core com contraste de cores** em todas as telas e nos estados com dados, e falham se
aparecer erro no console do navegador.

```bash
docker compose up -d --build
cd e2e
npm ci
npx playwright install chromium   # só na primeira vez
npx playwright test               # ~40 s, um teste por vez (todos mexem no mesmo realm)
npx playwright show-report        # relatório HTML, com trace e captura dos que falharem
```

Os testes rodam no host porque o navegador precisa chegar a `localhost:24400` e `localhost:28400`
(o issuer e os redirecionamentos usam esses endereços). Outra URL do frontend: `LAB_URL=http://… npx playwright test`.

## Configuração do Keycloak

O arquivo [`keycloak/keycloak.env`](keycloak/keycloak.env) é comentado linha a linha. Destaques:

- **Hostname v2**: `KC_HOSTNAME=http://localhost:28400` recebe a URL completa e é o que vai no claim `iss`.
  As opções antigas (`KC_HOSTNAME_URL`, `KC_HOSTNAME_STRICT_HTTPS`) foram removidas.
- **Issuer por rede**: o navegador usa `localhost:28400` e o backend `keycloak:28400`. Com
  `KC_HOSTNAME_BACKCHANNEL_DYNAMIC=true`, os endpoints de canal de trás seguem o endereço da requisição; no
  Quarkus, a JWKS é buscada pelo endereço interno e o issuer esperado fica fixo no público
  (`quarkus.oidc.token.issuer=http://localhost:28400/realms/lab`). Por isso a porta é a mesma dentro e fora
  do container.
- **Health na porta 9000** (interface de gerenciamento), com `KC_HEALTH_ENABLED=true`. A imagem não tem
  `curl`: o healthcheck usa o `/dev/tcp` do bash.
- **Admin inicial** por `KC_BOOTSTRAP_ADMIN_USERNAME/PASSWORD` (o antigo `KEYCLOAK_ADMIN` não existe mais).

Decisões do *preparar* que vale conhecer (todas pela Admin API, em `PreparacaoService`):

- **`aud` limpo**: o Keycloak põe no `aud` todo client cujos papéis aparecem no token (mapper *audience
  resolve* do scope `roles`). O lab remove esse mapper para o `aud` vir só do scope `lab-api-audience`, e
  desligar o audience mapper no módulo 5 realmente tira `lab-api` do token.
- **Token exchange**: na 26.8 o *Standard Token Exchange* (RFC 8693, V2) é ligado por client com o atributo
  `standard.token.exchange.enabled=true` (no `lab-bff`). Ele só troca tokens emitidos para quem pede (ou que
  o tenham no `aud`): um token do `lab-servico` recebe 403 `access_denied`, e pedir uma audiência que o token
  não tem dá 400 "Requested audience not available".
- **Filtros LDAP**: a federação usa `customUserSearchFilter=(!(uid=admin))` para não importar a conta
  técnica do LLDAP, e o mapper de grupos usa `(cn=lab-*)` para não trazer os grupos internos `lldap_*`.
  O mapper do primeiro nome usa `givenName` (o LLDAP não preenche `cn` com o prenome).
- **Importação sob demanda**: com federação, listar ou buscar usuários na Admin API importa do LDAP. Só
  `GET users/count` lê o banco local sem importar, e é o que a tela de federação usa para separar
  "importados" de "só no LDAP".
- **Step-up**: o fluxo `lab-navegador-step-up` (cookie ou formulários; nível 1 = usuário e senha, nível 2 =
  OTP, cada um com *Condition - level of authentication*) substitui o fluxo de navegador só no `lab-bff`,
  com `acr.loa.map={"senha":1,"mfa":2}`.
- **E-mail**: SMTP `mailpit:1025` sem autenticação e remetente `nao-responda@lab.local`; os links usam o
  `KC_HOSTNAME`, então abrem em `localhost:28400`.

O [`ldap/lldap.env`](ldap/lldap.env) explica a base DN (`dc=lab,dc=local`, usuários em `ou=people`, grupos em
`ou=groups`) e as sementes fixas que mantêm as senhas legíveis depois de um restart.

## Observações de segurança

Este é um ambiente de estudo e faz de propósito várias coisas que **nunca** se fazem em produção:

- O **admin bootstrap** (`admin`/`admin-lab-senha`) é fixo e nunca removido, e o backend usa esse admin do
  `master` para tudo. Em produção: admins nominais, o bootstrap removido, e automação por um client com conta
  de serviço e só os papéis de `realm-management` necessários.
- **HTTP sem TLS** em todos os serviços, inclusive LDAP (`ldap://`) e Postgres. Em produção: HTTPS
  obrigatório, `KC_HOSTNAME` fixo atrás de proxy (`KC_PROXY_HEADERS`), LDAPS e interface de gerenciamento
  (9000) fora do alcance público. As portas só são publicadas em `127.0.0.1`: não exponha este compose na rede.
- **Segredos de client fixos** e visíveis na tela inicial; senhas simples nos usuários de exemplo. Em
  produção, segredos num cofre (OpenBao), rotacionados, ou trocados por `private_key_jwt`/mTLS.
- As telas mostram **tokens inteiros e decodificados** (é o objetivo do lab), e os tokens do último login
  ficam no `sessionStorage` do navegador para as telas seguintes. No terminal, tokens, segredos, codes e
  senhas aparecem mascarados (`eyJh••••`). Numa aplicação real, tokens não ficam no armazenamento do
  navegador: use o padrão BFF com cookie `HttpOnly`.
- O **ROPC** só é ligado no client temporário `teste-ropc` durante os testes automatizados.
- O console da aplicação executa chamadas livres à Admin API, mas bloqueia as que derrubariam o laboratório:
  `DELETE /admin/realms/{realm}` (use **Recriar**), qualquer escrita em `/admin/realms/master/**`,
  `POST /admin/realms` e `partial-import`.
- Postgres, LLDAP e Mailpit usam senhas fixas, e o Mailpit aceita qualquer e-mail sem autenticação.
