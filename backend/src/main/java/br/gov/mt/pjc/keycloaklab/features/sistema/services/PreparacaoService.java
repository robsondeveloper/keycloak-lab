package br.gov.mt.pjc.keycloaklab.features.sistema.services;

import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.PassoPreparacaoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.enums.SituacaoPassoEnum;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.ldap.LdapClient;
import br.gov.mt.pjc.keycloaklab.shared.lldap.LldapClient;
import br.gov.mt.pjc.keycloaklab.shared.mailpit.MailpitClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import javax.naming.ldap.LdapContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Cria tudo o que o laboratório usa, de forma idempotente: só cria (ou corrige) o que falta. Cada passo é
 * uma ou mais chamadas à Admin API, exatamente como um script de "infra como código" faria com o
 * {@code kcadm.sh} ou com o provider do OpenTofu.
 */
@ApplicationScoped
public class PreparacaoService {

    private static final Logger LOG = Logger.getLogger(PreparacaoService.class);
    private static final String TIPO_USER_STORAGE = "org.keycloak.storage.UserStorageProvider";
    private static final String TIPO_MAPPER_LDAP = "org.keycloak.storage.ldap.mappers.LDAPStorageMapper";

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    LdapClient ldap;

    @Inject
    LldapClient lldap;

    @Inject
    MailpitClient mailpit;

    @Inject
    JsonMapper json;

    @ConfigProperty(name = "lab.bff.client-secret")
    String segredoBff;

    @ConfigProperty(name = "lab.servico.client-secret")
    String segredoServico;

    @ConfigProperty(name = "lab.api.client-secret")
    String segredoApi;

    @ConfigProperty(name = "lab.frontend.url")
    String urlFrontend;

    @ConfigProperty(name = "lab.backend.url-backchannel")
    String urlBackendBackchannel;

    @ConfigProperty(name = "lab.ldap.url-keycloak")
    String urlLdapKeycloak;

    @ConfigProperty(name = "lab.ldap.bind-dn")
    String bindDn;

    @ConfigProperty(name = "lab.ldap.senha")
    String senhaLdap;

    @ConfigProperty(name = "lab.ldap.base-dn")
    String baseDn;

    @ConfigProperty(name = "lab.smtp.host")
    String hostSmtp;

    @ConfigProperty(name = "lab.smtp.porta")
    String portaSmtp;

    public synchronized PreparacaoDto preparar() {
        // Primeira chamada visível: o login do admin no realm master (o mesmo que kcadm.sh config credentials)
        keycloak.invalidarTokenAdmin();
        keycloak.tokenAdmin();

        List<PassoPreparacaoDto> passos = new ArrayList<>();
        passos.add(realm());
        String idRealm = admin.realmOuNulo().path("id").asString();
        passos.add(scopeRolesSemAudienceResolve());
        passos.add(atributoDepartamento());
        String idFluxoStepUp = fluxoStepUp(passos);

        passos.add(cliente(clienteApi()));
        String idApi = admin.idCliente(Lab.CLIENT_API);
        passos.add(papeisApi(idApi));
        passos.add(scopeAudiencia());
        String idScopeAudiencia = admin.clientScope(Lab.SCOPE_AUDIENCIA).path("id").asString();

        passos.add(cliente(clienteSpa()));
        passos.add(cliente(clienteBff(idFluxoStepUp)));
        passos.add(cliente(clienteServico()));
        passos.add(cliente(clienteDispositivo()));
        for (String clientId : List.of(Lab.CLIENT_SPA, Lab.CLIENT_BFF, Lab.CLIENT_SERVICO, Lab.CLIENT_DISPOSITIVO)) {
            passos.add(escopoPadrao(clientId, idScopeAudiencia));
        }

        passos.add(papelRealm(Lab.PAPEL_CLIENTE, "Compra na loja e acompanha os próprios pedidos"));
        passos.add(papelRealm(Lab.PAPEL_VENDEDOR, "Registra pedidos"));
        passos.add(papelRealm(Lab.PAPEL_GERENTE, "Gerencia a loja (composto: inclui vendedor)"));
        passos.add(gerenteComposto());
        passos.add(papelContaServico(idApi));

        passos.add(grupo(Lab.GRUPO_CLIENTES, Lab.PAPEL_CLIENTE));
        passos.add(grupo(Lab.GRUPO_VENDAS, Lab.PAPEL_VENDEDOR));
        passos.add(grupo(Lab.GRUPO_GERENCIA, Lab.PAPEL_GERENTE));
        for (Lab.UsuarioLab usuario : Lab.USUARIOS) {
            passos.add(usuario(usuario));
        }

        passos.addAll(diretorioLldap());
        passos.add(federacao(idRealm));
        passos.add(mapperPrimeiroNome());
        passos.add(mapperGrupos());

        long alterados = passos.stream().filter(passo -> !SituacaoPassoEnum.JA_EXISTIA.name().equals(passo.getSituacao())).count();
        LOG.infof("Preparação do lab concluída: %d passos, %d alterados", passos.size(), alterados);
        return new PreparacaoDto(passos);
    }

    /**
     * Apaga só o que o lab criou: o realm lab inteiro (clients, usuários, sessões, federação), os usuários e
     * o grupo do lab no LLDAP e a caixa do Mailpit. Depois prepara de novo.
     */
    public synchronized PreparacaoDto recriar() {
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM).aceitar(404)
                .cli(Lab.KCADM + " delete realms/" + Lab.REALM));
        JsonNode diretorio = lldap.graphql("listar", "{ users { id } groups { id displayName } }", null);
        for (Lab.UsuarioLab usuario : Lab.USUARIOS_LDAP) {
            if (contem(diretorio.path("users"), "id", usuario.usuario())) {
                lldap.graphql("deleteUser", "mutation($id: String!) { deleteUser(userId: $id) { ok } }",
                        Map.of("id", usuario.usuario()));
            }
        }
        for (JsonNode grupo : diretorio.path("groups").values()) {
            if (Lab.GRUPO_LDAP.equals(grupo.path("displayName").asString())) {
                lldap.graphql("deleteGroup", "mutation($id: Int!) { deleteGroup(groupId: $id) { ok } }",
                        Map.of("id", grupo.path("id").asInt()));
            }
        }
        mailpit.delete("/api/v1/messages");
        return preparar();
    }

    // ---------------------------------------------------------------------------------------------
    // Realm
    // ---------------------------------------------------------------------------------------------

    private PassoPreparacaoDto realm() {
        String rotulo = "Realm " + Lab.REALM + " (" + Lab.REALM_NOME + ")";
        Map<String, Object> desejado = new LinkedHashMap<>();
        desejado.put("displayName", Lab.REALM_NOME);
        desejado.put("enabled", true);
        desejado.put("loginWithEmailAllowed", true);
        desejado.put("registrationAllowed", false);
        desejado.put("resetPasswordAllowed", true);
        desejado.put("bruteForceProtected", true);
        desejado.put("failureFactor", Lab.FALHAS_FORCA_BRUTA);
        desejado.put("passwordPolicy", Lab.POLITICA_SENHA);
        desejado.put("eventsEnabled", true);
        desejado.put("adminEventsEnabled", true);
        desejado.put("adminEventsDetailsEnabled", true);
        desejado.put("internationalizationEnabled", true);
        desejado.put("defaultLocale", "pt-BR");

        JsonNode atual = admin.realmOuNulo();
        if (atual == null) {
            Map<String, Object> corpo = new LinkedHashMap<>();
            corpo.put("realm", Lab.REALM);
            corpo.putAll(desejado);
            corpo.put("supportedLocales", List.of("pt-BR", "en"));
            corpo.put("permanentLockout", false);
            corpo.put("waitIncrementSeconds", 60);
            corpo.put("maxFailureWaitSeconds", 900);
            corpo.put("sslRequired", "external");
            corpo.put("accessTokenLifespan", 300);
            corpo.put("ssoSessionIdleTimeout", 1800);
            corpo.put("smtpServer", smtp());
            keycloak.exigir(RequisicaoKeycloak.post("/admin/realms").corpo(corpo));
            return passo(rotulo, SituacaoPassoEnum.CRIADO);
        }
        boolean igual = desejado.entrySet().stream().allMatch(campo -> igual(atual.path(campo.getKey()), campo.getValue()))
                && hostSmtp.equals(atual.path("smtpServer").path("host").asString(""))
                && Lab.REMETENTE.equals(atual.path("smtpServer").path("from").asString(""));
        if (igual) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        Map<String, Object> corpo = new LinkedHashMap<>(desejado);
        corpo.put("smtpServer", smtp());
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM).corpo(corpo));
        return passo(rotulo, SituacaoPassoEnum.ATUALIZADO);
    }

    private Map<String, String> smtp() {
        Map<String, String> smtp = new LinkedHashMap<>();
        smtp.put("host", hostSmtp);
        smtp.put("port", portaSmtp);
        smtp.put("from", Lab.REMETENTE);
        smtp.put("fromDisplayName", Lab.REALM_NOME);
        smtp.put("ssl", "false");
        smtp.put("starttls", "false");
        smtp.put("auth", "false");
        return smtp;
    }

    /**
     * O scope padrão "roles" traz o mapper "audience resolve", que põe no aud todo client cujos papéis
     * aparecem no token. No lab ele sai, para que a audiência venha só do scope lab-api-audience
     * (e o experimento "remova o audience mapper" do módulo 5 funcione).
     */
    private PassoPreparacaoDto scopeRolesSemAudienceResolve() {
        String rotulo = "Scope roles sem o mapper \"audience resolve\" (aud só pelo lab-api-audience)";
        JsonNode roles = admin.clientScope("roles");
        String caminho = Lab.ADMIN_REALM + "/client-scopes/" + roles.path("id").asString() + "/protocol-mappers/models";
        JsonNode mappers = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        boolean removeu = false;
        for (JsonNode mapper : mappers.values()) {
            if ("oidc-audience-resolve-mapper".equals(mapper.path("protocolMapper").asString())) {
                keycloak.exigir(RequisicaoKeycloak.delete(caminho + "/" + mapper.path("id").asString()));
                removeu = true;
            }
        }
        return passo(rotulo, removeu ? SituacaoPassoEnum.ATUALIZADO : SituacaoPassoEnum.JA_EXISTIA);
    }

    /** Declara o atributo "departamento" no user profile (no Keycloak 26, atributos não declarados são recusados). */
    private PassoPreparacaoDto atributoDepartamento() {
        String rotulo = "User profile: atributo " + Lab.ATRIBUTO_DEPARTAMENTO;
        String caminho = Lab.ADMIN_REALM + "/users/profile";
        JsonNode perfil = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        if (contem(perfil.path("attributes"), "name", Lab.ATRIBUTO_DEPARTAMENTO)) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        ObjectNode novo = (ObjectNode) perfil.deepCopy();
        ObjectNode atributo = json.createObjectNode();
        atributo.put("name", Lab.ATRIBUTO_DEPARTAMENTO);
        atributo.put("displayName", "Departamento");
        atributo.put("multivalued", false);
        ObjectNode permissoes = atributo.putObject("permissions");
        permissoes.putArray("view").add("admin").add("user");
        permissoes.putArray("edit").add("admin");
        ((ArrayNode) novo.withArray("attributes")).add(atributo);
        keycloak.exigir(RequisicaoKeycloak.put(caminho).corpo(novo));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    // ---------------------------------------------------------------------------------------------
    // Fluxo de step-up: Cookie | (nível 1: usuário e senha) | (nível 2: OTP)
    // ---------------------------------------------------------------------------------------------

    private String fluxoStepUp(List<PassoPreparacaoDto> passos) {
        String rotulo = "Fluxo " + Lab.FLUXO_STEP_UP + " (acr senha = nível 1, mfa = nível 2 com OTP)";
        String base = Lab.ADMIN_REALM + "/authentication/flows";
        JsonNode fluxos = keycloak.exigir(RequisicaoKeycloak.get(base)).getCorpo();
        for (JsonNode fluxo : fluxos.values()) {
            if (Lab.FLUXO_STEP_UP.equals(fluxo.path("alias").asString())) {
                passos.add(passo(rotulo, SituacaoPassoEnum.JA_EXISTIA));
                return fluxo.path("id").asString();
            }
        }
        keycloak.exigir(RequisicaoKeycloak.post(base).corpo(Map.of(
                "alias", Lab.FLUXO_STEP_UP,
                "description", "Login do lab-bff com step-up por acr_values: senha (1) ou senha + OTP (2)",
                "providerId", "basic-flow", "topLevel", true, "builtIn", false)));
        execucao(Lab.FLUXO_STEP_UP, "auth-cookie", "ALTERNATIVE", null);
        subfluxo(Lab.FLUXO_STEP_UP, "lab-step-up-formularios", "ALTERNATIVE");
        subfluxo("lab-step-up-formularios", "lab-step-up-nivel-1", "CONDITIONAL");
        execucao("lab-step-up-nivel-1", "conditional-level-of-authentication", "REQUIRED",
                Map.of("alias", "lab-nivel-1", "config", Map.of("loa-condition-level", "1", "loa-max-age", "36000")));
        execucao("lab-step-up-nivel-1", "auth-username-password-form", "REQUIRED", null);
        subfluxo("lab-step-up-formularios", "lab-step-up-nivel-2", "CONDITIONAL");
        execucao("lab-step-up-nivel-2", "conditional-level-of-authentication", "REQUIRED",
                Map.of("alias", "lab-nivel-2", "config", Map.of("loa-condition-level", "2", "loa-max-age", "0")));
        execucao("lab-step-up-nivel-2", "auth-otp-form", "REQUIRED", null);
        passos.add(passo(rotulo, SituacaoPassoEnum.CRIADO));
        for (JsonNode fluxo : keycloak.exigir(RequisicaoKeycloak.get(base)).getCorpo().values()) {
            if (Lab.FLUXO_STEP_UP.equals(fluxo.path("alias").asString())) {
                return fluxo.path("id").asString();
            }
        }
        return null;
    }

    private void subfluxo(String pai, String alias, String requisito) {
        keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/authentication/flows/" + pai + "/executions/flow")
                .corpo(Map.of("alias", alias, "type", "basic-flow", "provider", "registration-page-form",
                        "description", "Subfluxo do step-up do lab")));
        ajustarRequisito(pai, alias, requisito);
    }

    private void execucao(String fluxo, String provedor, String requisito, Map<String, Object> configuracao) {
        RespostaKeycloak criada = keycloak.exigir(RequisicaoKeycloak.post(
                Lab.ADMIN_REALM + "/authentication/flows/" + fluxo + "/executions/execution").corpo(Map.of("provider", provedor)));
        String id = ajustarRequisito(fluxo, provedor, requisito);
        if (configuracao != null) {
            keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/authentication/executions/"
                    + (id != null ? id : criada.idCriado()) + "/config").corpo(configuracao));
        }
    }

    /** Acha a execução de primeiro nível (por provedor ou alias do subfluxo) e define o requisito. */
    private String ajustarRequisito(String fluxo, String chave, String requisito) {
        String caminho = Lab.ADMIN_REALM + "/authentication/flows/" + fluxo + "/executions";
        JsonNode execucoes = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        for (JsonNode execucao : execucoes.values()) {
            boolean mesma = chave.equals(execucao.path("providerId").asString(null))
                    || chave.equals(execucao.path("displayName").asString(null));
            if (mesma && execucao.path("level").asInt() == 0) {
                ObjectNode corpo = (ObjectNode) execucao.deepCopy();
                corpo.put("requirement", requisito);
                keycloak.exigir(RequisicaoKeycloak.put(caminho).corpo(corpo));
                return execucao.path("id").asString();
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------
    // Clients
    // ---------------------------------------------------------------------------------------------

    private Map<String, Object> clienteApi() {
        Map<String, Object> cliente = base(Lab.CLIENT_API, "API da loja (resource server)",
                "Representa a API protegida: é a audiência dos tokens e dona dos client roles. Todos os fluxos desligados.");
        cliente.put("publicClient", false);
        cliente.put("secret", segredoApi);
        cliente.put("standardFlowEnabled", false);
        cliente.put("serviceAccountsEnabled", false);
        cliente.put("attributes", Map.of("oauth2.device.authorization.grant.enabled", "false"));
        return cliente;
    }

    private Map<String, Object> clienteSpa() {
        Map<String, Object> cliente = base(Lab.CLIENT_SPA, "SPA da loja (público)",
                "Aplicação no navegador: sem segredo, protegida por PKCE S256.");
        cliente.put("publicClient", true);
        cliente.put("standardFlowEnabled", true);
        cliente.put("redirectUris", List.of(urlFrontend + "/*", urlFrontendDev() + "/*"));
        cliente.put("webOrigins", List.of(urlFrontend, urlFrontendDev()));
        cliente.put("attributes", Map.of(
                "pkce.code.challenge.method", "S256",
                "post.logout.redirect.uris", urlFrontend + "/*##" + urlFrontendDev() + "/*"));
        return cliente;
    }

    private Map<String, Object> clienteBff(String idFluxoStepUp) {
        Map<String, Object> cliente = base(Lab.CLIENT_BFF, "BFF da loja (confidencial)",
                "Backend for frontend: guarda o segredo, troca o code no servidor e recebe o backchannel logout.");
        cliente.put("publicClient", false);
        cliente.put("secret", segredoBff);
        cliente.put("standardFlowEnabled", true);
        cliente.put("frontchannelLogout", false);
        cliente.put("redirectUris", List.of(urlFrontend + "/v1/fluxos/callback", urlFrontendDev() + "/v1/fluxos/callback"));
        cliente.put("webOrigins", List.of(urlFrontend, urlFrontendDev()));
        Map<String, String> atributos = new LinkedHashMap<>();
        atributos.put("pkce.code.challenge.method", "S256");
        atributos.put("post.logout.redirect.uris", urlFrontend + "/*##" + urlFrontendDev() + "/*");
        atributos.put("backchannel.logout.url", urlBackendBackchannel + "/v1/fluxos/backchannel-logout");
        atributos.put("backchannel.logout.session.required", "true");
        atributos.put("backchannel.logout.revoke.offline.tokens", "false");
        atributos.put("standard.token.exchange.enabled", "true");
        atributos.put("acr.loa.map", "{\"" + Lab.ACR_SENHA + "\":1,\"" + Lab.ACR_MFA + "\":2}");
        cliente.put("attributes", atributos);
        if (idFluxoStepUp != null) {
            cliente.put("authenticationFlowBindingOverrides", Map.of("browser", idFluxoStepUp));
        }
        return cliente;
    }

    private Map<String, Object> clienteServico() {
        Map<String, Object> cliente = base(Lab.CLIENT_SERVICO, "Serviço de faturamento",
                "Serviço a serviço: só client credentials (service account), sem pessoas.");
        cliente.put("publicClient", false);
        cliente.put("secret", segredoServico);
        cliente.put("standardFlowEnabled", false);
        cliente.put("serviceAccountsEnabled", true);
        return cliente;
    }

    private Map<String, Object> clienteDispositivo() {
        Map<String, Object> cliente = base(Lab.CLIENT_DISPOSITIVO, "TV da loja (dispositivo)",
                "Aparelho sem teclado: OAuth 2.0 Device Authorization Grant.");
        cliente.put("publicClient", true);
        cliente.put("standardFlowEnabled", false);
        cliente.put("attributes", Map.of("oauth2.device.authorization.grant.enabled", "true"));
        return cliente;
    }

    private static Map<String, Object> base(String clientId, String nome, String descricao) {
        Map<String, Object> cliente = new LinkedHashMap<>();
        cliente.put("clientId", clientId);
        cliente.put("name", nome);
        cliente.put("description", descricao);
        cliente.put("enabled", true);
        cliente.put("protocol", "openid-connect");
        cliente.put("directAccessGrantsEnabled", false);
        cliente.put("implicitFlowEnabled", false);
        cliente.put("serviceAccountsEnabled", false);
        cliente.put("redirectUris", List.of());
        cliente.put("webOrigins", List.of());
        return cliente;
    }

    private String urlFrontendDev() {
        // ng serve local: mesma porta + 1 (24401)
        int porta = Integer.parseInt(urlFrontend.replaceAll(".*:(\\d+).*", "$1"));
        return urlFrontend.replaceAll(":\\d+", ":" + (porta + 1));
    }

    /** Cria o client ou corrige os campos que divergem (ex.: segredo rotacionado, redirect URI removido). */
    private PassoPreparacaoDto cliente(Map<String, Object> desejado) {
        String clientId = (String) desejado.get("clientId");
        String rotulo = "Client " + clientId + " (" + desejado.get("name") + ")";
        JsonNode atual = admin.clienteOuNulo(clientId);
        if (atual == null) {
            keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/clients").corpo(desejado));
            return passo(rotulo, SituacaoPassoEnum.CRIADO);
        }
        boolean igual = true;
        for (Map.Entry<String, Object> campo : desejado.entrySet()) {
            Object valor = campo.getValue();
            if (valor instanceof Map<?, ?> mapa) {
                JsonNode noAtual = atual.path(campo.getKey());
                for (Map.Entry<?, ?> sub : mapa.entrySet()) {
                    igual &= igual(noAtual.path(String.valueOf(sub.getKey())), sub.getValue());
                }
            } else {
                igual &= igual(atual.path(campo.getKey()), valor);
            }
        }
        if (igual) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        ObjectNode corpo = (ObjectNode) atual.deepCopy();
        for (Map.Entry<String, Object> campo : desejado.entrySet()) {
            if (campo.getValue() instanceof Map<?, ?> mapa && corpo.path(campo.getKey()).isObject()) {
                ObjectNode sub = (ObjectNode) corpo.get(campo.getKey());
                mapa.forEach((chave, valor) -> sub.set(String.valueOf(chave), json.valueToTree(valor)));
            } else {
                corpo.set(campo.getKey(), json.valueToTree(campo.getValue()));
            }
        }
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/clients/" + atual.path("id").asString()).corpo(corpo));
        return passo(rotulo, SituacaoPassoEnum.ATUALIZADO);
    }

    private PassoPreparacaoDto papeisApi(String idApi) {
        String rotulo = "Client roles de lab-api: " + String.join(", ", Lab.PAPEIS_API);
        String caminho = Lab.ADMIN_REALM + "/clients/" + idApi + "/roles";
        JsonNode existentes = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        boolean criou = false;
        Map<String, String> descricoes = Map.of(
                Lab.PAPEL_PEDIDOS_LER, "Ler pedidos",
                Lab.PAPEL_PEDIDOS_ESCREVER, "Criar pedidos",
                Lab.PAPEL_RELATORIOS_VER, "Ver relatórios de vendas");
        for (String papel : Lab.PAPEIS_API) {
            if (!contem(existentes, "name", papel)) {
                keycloak.exigir(RequisicaoKeycloak.post(caminho).corpo(Map.of("name", papel, "description", descricoes.get(papel))));
                criou = true;
            }
        }
        return passo(rotulo, criou ? SituacaoPassoEnum.CRIADO : SituacaoPassoEnum.JA_EXISTIA);
    }

    /** Client scope que põe "lab-api" no aud (audience mapper). O preparar recoloca o mapper se ele sumiu. */
    private PassoPreparacaoDto scopeAudiencia() {
        String rotulo = "Client scope " + Lab.SCOPE_AUDIENCIA + " (audience mapper → lab-api)";
        JsonNode scope = admin.clientScopeOuNulo(Lab.SCOPE_AUDIENCIA);
        if (scope == null) {
            Map<String, Object> corpo = new LinkedHashMap<>();
            corpo.put("name", Lab.SCOPE_AUDIENCIA);
            corpo.put("description", "Coloca lab-api no claim aud: a API só aceita tokens feitos para ela");
            corpo.put("protocol", "openid-connect");
            corpo.put("attributes", Map.of("include.in.token.scope", "false", "display.on.consent.screen", "false"));
            corpo.put("protocolMappers", List.of(mapperAudiencia()));
            keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/client-scopes").corpo(corpo));
            return passo(rotulo, SituacaoPassoEnum.CRIADO);
        }
        String caminho = Lab.ADMIN_REALM + "/client-scopes/" + scope.path("id").asString() + "/protocol-mappers/models";
        JsonNode mappers = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        if (contem(mappers, "name", Lab.MAPPER_AUDIENCIA)) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        keycloak.exigir(RequisicaoKeycloak.post(caminho).corpo(mapperAudiencia()));
        return passo(rotulo, SituacaoPassoEnum.ATUALIZADO);
    }

    public static Map<String, Object> mapperAudiencia() {
        return Map.of(
                "name", Lab.MAPPER_AUDIENCIA,
                "protocol", "openid-connect",
                "protocolMapper", "oidc-audience-mapper",
                "config", Map.of(
                        "included.client.audience", Lab.CLIENT_API,
                        "access.token.claim", "true",
                        "id.token.claim", "false",
                        "introspection.token.claim", "true"));
    }

    private PassoPreparacaoDto escopoPadrao(String clientId, String idScope) {
        String rotulo = "Scope " + Lab.SCOPE_AUDIENCIA + " como padrão em " + clientId;
        String idCliente = admin.idCliente(clientId);
        String caminho = Lab.ADMIN_REALM + "/clients/" + idCliente + "/default-client-scopes";
        JsonNode escopos = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        if (contem(escopos, "name", Lab.SCOPE_AUDIENCIA)) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        keycloak.exigir(RequisicaoKeycloak.put(caminho + "/" + idScope));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    // ---------------------------------------------------------------------------------------------
    // Papéis, grupos e usuários
    // ---------------------------------------------------------------------------------------------

    private PassoPreparacaoDto papelRealm(String nome, String descricao) {
        String rotulo = "Papel de realm " + nome;
        if (admin.papelRealmOuNulo(nome) != null) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/roles").corpo(Map.of("name", nome, "description", descricao)));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto gerenteComposto() {
        String rotulo = "Papel gerente composto (inclui vendedor)";
        String caminho = Lab.ADMIN_REALM + "/roles/" + Lab.PAPEL_GERENTE + "/composites";
        JsonNode compostos = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        if (contem(compostos, "name", Lab.PAPEL_VENDEDOR)) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        JsonNode vendedor = admin.papelRealm(Lab.PAPEL_VENDEDOR);
        keycloak.exigir(RequisicaoKeycloak.post(caminho).corpo(List.of(vendedor))
                .cli(Lab.KCADM + " add-roles -r " + Lab.REALM + " --rname " + Lab.PAPEL_GERENTE + " --rolename " + Lab.PAPEL_VENDEDOR));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto papelContaServico(String idApi) {
        String rotulo = "Service account de lab-servico com o papel " + Lab.PAPEL_PEDIDOS_LER;
        String idServico = admin.idCliente(Lab.CLIENT_SERVICO);
        JsonNode contaServico = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + idServico
                + "/service-account-user")).getCorpo();
        String caminho = Lab.ADMIN_REALM + "/users/" + contaServico.path("id").asString() + "/role-mappings/clients/" + idApi;
        JsonNode atuais = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        if (contem(atuais, "name", Lab.PAPEL_PEDIDOS_LER)) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        JsonNode papel = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + idApi + "/roles/"
                + Lab.PAPEL_PEDIDOS_LER)).getCorpo();
        keycloak.exigir(RequisicaoKeycloak.post(caminho).corpo(List.of(papel))
                .cli(Lab.KCADM + " add-roles -r " + Lab.REALM + " --uusername service-account-" + Lab.CLIENT_SERVICO
                        + " --cclientid " + Lab.CLIENT_API + " --rolename " + Lab.PAPEL_PEDIDOS_LER));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    private PassoPreparacaoDto grupo(String nome, String papel) {
        String rotulo = "Grupo /" + nome + " com o papel " + papel;
        JsonNode grupo = admin.grupoOuNulo(nome);
        SituacaoPassoEnum situacao = SituacaoPassoEnum.JA_EXISTIA;
        String id;
        if (grupo == null) {
            id = keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/groups").corpo(Map.of("name", nome))).idCriado();
            situacao = SituacaoPassoEnum.CRIADO;
        } else {
            id = grupo.path("id").asString();
        }
        String caminho = Lab.ADMIN_REALM + "/groups/" + id + "/role-mappings/realm";
        JsonNode papeis = keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo();
        if (!contem(papeis, "name", papel)) {
            keycloak.exigir(RequisicaoKeycloak.post(caminho).corpo(List.of(admin.papelRealm(papel)))
                    .cli(Lab.KCADM + " add-roles -r " + Lab.REALM + " --gname " + nome + " --rolename " + papel));
            if (situacao == SituacaoPassoEnum.JA_EXISTIA) {
                situacao = SituacaoPassoEnum.ATUALIZADO;
            }
        }
        return passo(rotulo, situacao);
    }

    private PassoPreparacaoDto usuario(Lab.UsuarioLab usuario) {
        String rotulo = "Usuário " + usuario.usuario() + " (" + usuario.email() + ", grupo /" + usuario.grupo() + ")";
        JsonNode atual = admin.usuarioOuNulo(usuario.usuario());
        if (atual == null) {
            Map<String, Object> corpo = new LinkedHashMap<>();
            corpo.put("username", usuario.usuario());
            corpo.put("email", usuario.email());
            corpo.put("firstName", usuario.nome());
            corpo.put("lastName", usuario.sobrenome());
            corpo.put("enabled", true);
            corpo.put("emailVerified", true);
            corpo.put("credentials", List.of(Map.of("type", "password", "value", usuario.senha(), "temporary", false)));
            corpo.put("groups", List.of("/" + usuario.grupo()));
            keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/users").corpo(corpo));
            return passo(rotulo, SituacaoPassoEnum.CRIADO);
        }
        String id = atual.path("id").asString();
        JsonNode grupos = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/" + id + "/groups")).getCorpo();
        if (contem(grupos, "name", usuario.grupo())) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        JsonNode grupo = admin.grupoOuNulo(usuario.grupo());
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/users/" + id + "/groups/" + grupo.path("id").asString()));
        return passo(rotulo, SituacaoPassoEnum.ATUALIZADO);
    }

    // ---------------------------------------------------------------------------------------------
    // Diretório LLDAP e federação
    // ---------------------------------------------------------------------------------------------

    private List<PassoPreparacaoDto> diretorioLldap() {
        List<PassoPreparacaoDto> passos = new ArrayList<>();
        JsonNode diretorio = lldap.graphql("listar", "{ users { id } groups { id displayName users { id } } }", null);
        for (Lab.UsuarioLab usuario : Lab.USUARIOS_LDAP) {
            String dn = "uid=" + usuario.usuario() + "," + ldap.usuariosDn();
            String rotulo = "Usuário " + usuario.usuario() + " no LLDAP (" + dn + ")";
            SituacaoPassoEnum situacao = SituacaoPassoEnum.JA_EXISTIA;
            if (!contem(diretorio.path("users"), "id", usuario.usuario())) {
                Map<String, Object> novo = new LinkedHashMap<>();
                novo.put("id", usuario.usuario());
                novo.put("email", usuario.email());
                novo.put("displayName", usuario.nome() + " " + usuario.sobrenome());
                novo.put("firstName", usuario.nome());
                novo.put("lastName", usuario.sobrenome());
                lldap.graphql("createUser", "mutation($user: CreateUserInput!) { createUser(user: $user) { id email } }",
                        Map.of("user", novo));
                situacao = SituacaoPassoEnum.CRIADO;
            }
            // A senha não pode ser lida: o preparar confere com um BIND como o usuário e, se falhar (49),
            // grava com a operação estendida Password Modify (a API GraphQL do LLDAP não aceita senhas)
            if (!ldap.autentica(dn, usuario.senha())) {
                LdapContext contexto = ldap.conectar();
                try {
                    ldap.definirSenha(contexto, dn, usuario.senha());
                } finally {
                    LdapClient.fechar(contexto);
                }
                if (situacao == SituacaoPassoEnum.JA_EXISTIA) {
                    situacao = SituacaoPassoEnum.ATUALIZADO;
                }
            }
            passos.add(passo(rotulo, situacao));
        }

        String rotuloGrupo = "Grupo " + Lab.GRUPO_LDAP + " no LLDAP (com diego)";
        Integer idGrupo = null;
        boolean diegoNoGrupo = false;
        for (JsonNode grupo : diretorio.path("groups").values()) {
            if (Lab.GRUPO_LDAP.equals(grupo.path("displayName").asString())) {
                idGrupo = grupo.path("id").asInt();
                diegoNoGrupo = contem(grupo.path("users"), "id", "diego");
            }
        }
        SituacaoPassoEnum situacao = SituacaoPassoEnum.JA_EXISTIA;
        if (idGrupo == null) {
            idGrupo = lldap.graphql("createGroup", "mutation($nome: String!) { createGroup(name: $nome) { id displayName } }",
                    Map.of("nome", Lab.GRUPO_LDAP)).path("createGroup").path("id").asInt();
            situacao = SituacaoPassoEnum.CRIADO;
        }
        if (!diegoNoGrupo) {
            lldap.graphql("addUserToGroup", "mutation($u: String!, $g: Int!) { addUserToGroup(userId: $u, groupId: $g) { ok } }",
                    Map.of("u", "diego", "g", idGrupo));
            if (situacao == SituacaoPassoEnum.JA_EXISTIA) {
                situacao = SituacaoPassoEnum.ATUALIZADO;
            }
        }
        passos.add(passo(rotuloGrupo, situacao));
        return passos;
    }

    private JsonNode componenteFederacao() {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/components")
                .consulta("type", TIPO_USER_STORAGE).consulta("name", Lab.FEDERACAO)).getCorpo();
        return lista.isArray() && !lista.isEmpty() ? lista.get(0) : null;
    }

    private PassoPreparacaoDto federacao(String idRealm) {
        String rotulo = "Federação LDAP " + Lab.FEDERACAO + " (" + urlLdapKeycloak + ", READ_ONLY)";
        Map<String, String> config = new LinkedHashMap<>();
        config.put("enabled", "true");
        config.put("priority", "0");
        config.put("vendor", "other");
        config.put("connectionUrl", urlLdapKeycloak);
        config.put("authType", "simple");
        config.put("bindDn", bindDn);
        config.put("usersDn", "ou=people," + baseDn);
        config.put("usernameLDAPAttribute", "uid");
        config.put("rdnLDAPAttribute", "uid");
        config.put("uuidLDAPAttribute", "uid");
        config.put("userObjectClasses", "person");
        // O admin do próprio LLDAP mora em ou=people: o filtro o deixa fora do realm lab
        config.put("customUserSearchFilter", "(!(uid=admin))");
        config.put("searchScope", "1");
        config.put("editMode", "READ_ONLY");
        config.put("importEnabled", "true");
        config.put("syncRegistrations", "false");
        config.put("pagination", "false");
        config.put("trustEmail", "true");
        config.put("usePasswordModifyExtendedOp", "true");
        config.put("fullSyncPeriod", "-1");
        config.put("changedSyncPeriod", "-1");
        config.put("cachePolicy", "DEFAULT");

        JsonNode atual = componenteFederacao();
        if (atual == null) {
            Map<String, Object> corpo = new LinkedHashMap<>();
            corpo.put("name", Lab.FEDERACAO);
            corpo.put("providerId", "ldap");
            corpo.put("providerType", TIPO_USER_STORAGE);
            corpo.put("parentId", idRealm);
            Map<String, List<String>> lista = new LinkedHashMap<>();
            config.forEach((chave, valor) -> lista.put(chave, List.of(valor)));
            lista.put("bindCredential", List.of(senhaLdap));
            corpo.put("config", lista);
            keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/components").corpo(corpo));
            return passo(rotulo, SituacaoPassoEnum.CRIADO);
        }
        Set<String> divergentes = new HashSet<>();
        config.forEach((chave, valor) -> {
            if (!valor.equals(atual.path("config").path(chave).path(0).asString(null))) {
                divergentes.add(chave);
            }
        });
        if (divergentes.isEmpty()) {
            return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
        }
        ObjectNode corpo = (ObjectNode) atual.deepCopy();
        ObjectNode configuracao = corpo.withObject("config");
        config.forEach((chave, valor) -> configuracao.putArray(chave).add(valor));
        configuracao.putArray("bindCredential").add(senhaLdap);
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/components/" + atual.path("id").asString()).corpo(corpo));
        return passo(rotulo + " — corrigido: " + String.join(", ", divergentes), SituacaoPassoEnum.ATUALIZADO);
    }

    private JsonNode mappersFederacao(String idFederacao) {
        return keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/components")
                .consulta("parent", idFederacao).consulta("type", TIPO_MAPPER_LDAP)).getCorpo();
    }

    /** No LLDAP o primeiro nome fica em givenName (o mapper padrão do Keycloak lê cn). */
    private PassoPreparacaoDto mapperPrimeiroNome() {
        String rotulo = "Mapper \"first name\" da federação lendo givenName";
        String idFederacao = Objects.requireNonNull(componenteFederacao()).path("id").asString();
        for (JsonNode mapper : mappersFederacao(idFederacao).values()) {
            if ("first name".equals(mapper.path("name").asString())) {
                if ("givenName".equals(mapper.path("config").path("ldap.attribute").path(0).asString(""))) {
                    return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
                }
                ObjectNode corpo = (ObjectNode) mapper.deepCopy();
                corpo.withObject("config").putArray("ldap.attribute").add("givenName");
                keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/components/" + mapper.path("id").asString()).corpo(corpo));
                return passo(rotulo, SituacaoPassoEnum.ATUALIZADO);
            }
        }
        return passo(rotulo + " (mapper padrão ausente)", SituacaoPassoEnum.JA_EXISTIA);
    }

    private PassoPreparacaoDto mapperGrupos() {
        String rotulo = "Mapper de grupos da federação (" + Lab.MAPPER_GRUPOS_LDAP + ", ou=groups, só cn=lab-*)";
        String idFederacao = Objects.requireNonNull(componenteFederacao()).path("id").asString();
        Map<String, String> config = new LinkedHashMap<>();
        config.put("groups.dn", "ou=groups," + baseDn);
        // O LLDAP tem grupos internos (lldap_admin, lldap_password_manager...): só os do lab entram
        config.put("groups.ldap.filter", "(cn=lab-*)");
        config.put("group.name.ldap.attribute", "cn");
        config.put("group.object.classes", "groupOfUniqueNames");
        config.put("preserve.group.inheritance", "false");
        config.put("membership.ldap.attribute", "member");
        config.put("membership.attribute.type", "DN");
        config.put("membership.user.ldap.attribute", "uid");
        config.put("mode", "READ_ONLY");
        config.put("user.roles.retrieve.strategy", "LOAD_GROUPS_BY_MEMBER_ATTRIBUTE");
        config.put("memberof.ldap.attribute", "memberOf");
        config.put("drop.non.existing.groups.during.sync", "false");
        config.put("ignore.missing.groups", "false");
        for (JsonNode mapper : mappersFederacao(idFederacao).values()) {
            if (!Lab.MAPPER_GRUPOS_LDAP.equals(mapper.path("name").asString())) {
                continue;
            }
            boolean igual = config.entrySet().stream().allMatch(campo ->
                    campo.getValue().equals(mapper.path("config").path(campo.getKey()).path(0).asString(null)));
            if (igual) {
                return passo(rotulo, SituacaoPassoEnum.JA_EXISTIA);
            }
            ObjectNode corpo = (ObjectNode) mapper.deepCopy();
            ObjectNode configuracao = corpo.withObject("config");
            config.forEach((chave, valor) -> configuracao.putArray(chave).add(valor));
            keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/components/" + mapper.path("id").asString()).corpo(corpo));
            return passo(rotulo, SituacaoPassoEnum.ATUALIZADO);
        }
        Map<String, List<String>> lista = new LinkedHashMap<>();
        config.forEach((chave, valor) -> lista.put(chave, List.of(valor)));
        keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/components").corpo(Map.of(
                "name", Lab.MAPPER_GRUPOS_LDAP,
                "providerId", "group-ldap-mapper",
                "providerType", TIPO_MAPPER_LDAP,
                "parentId", idFederacao,
                "config", lista)));
        return passo(rotulo, SituacaoPassoEnum.CRIADO);
    }

    // ---------------------------------------------------------------------------------------------

    private static boolean contem(JsonNode lista, String campo, String valor) {
        for (JsonNode item : lista.values()) {
            if (valor.equals(item.path(campo).asString(null))) {
                return true;
            }
        }
        return false;
    }

    /** Compara um valor desejado (texto, número, booleano ou lista) com o nó devolvido pelo Keycloak. */
    private boolean igual(JsonNode atual, Object desejado) {
        if (desejado instanceof List<?> lista) {
            if (!atual.isArray() || atual.size() != lista.size()) {
                return false;
            }
            Set<String> valores = new HashSet<>();
            atual.values().forEach(item -> valores.add(item.asString()));
            return lista.stream().allMatch(item -> valores.contains(String.valueOf(item)));
        }
        if (atual.isMissingNode() || atual.isNull()) {
            return false;
        }
        return String.valueOf(desejado).equals(atual.isValueNode() ? atual.asString() : atual.toString());
    }

    private static PassoPreparacaoDto passo(String descricao, SituacaoPassoEnum situacao) {
        return new PassoPreparacaoDto(descricao, situacao.name());
    }
}
