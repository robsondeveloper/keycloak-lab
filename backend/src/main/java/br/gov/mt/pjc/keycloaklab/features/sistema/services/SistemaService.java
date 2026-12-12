package br.gov.mt.pjc.keycloaklab.features.sistema.services;

import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.AdminCredencialDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.ClienteCredencialDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.ContagensDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.CredenciaisDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.DependenciaDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.DiscoveryDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.EnderecoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.RealmResumoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.SaudeDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.StatusDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.UsuarioCredencialDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.enums.EstadoServidorEnum;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.http.DependenciaIndisponivelException;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.ldap.LdapClient;
import br.gov.mt.pjc.keycloaklab.shared.mailpit.MailpitClient;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class SistemaService {

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    LdapClient ldap;

    @Inject
    MailpitClient mailpit;

    @Inject
    PreparacaoService preparacao;

    @Inject
    RegistroChamadas registro;

    @ConfigProperty(name = "lab.admin.usuario")
    String usuarioAdmin;

    @ConfigProperty(name = "lab.admin.senha")
    String senhaAdmin;

    @ConfigProperty(name = "lab.bff.client-secret")
    String segredoBff;

    @ConfigProperty(name = "lab.servico.client-secret")
    String segredoServico;

    @ConfigProperty(name = "lab.api.client-secret")
    String segredoApi;

    @ConfigProperty(name = "lab.frontend.url")
    String urlFrontend;

    @ConfigProperty(name = "lab.lldap.url-publica")
    String urlLldapPublica;

    @ConfigProperty(name = "lab.mailpit.url-publica")
    String urlMailpitPublica;

    @ConfigProperty(name = "lab.ldap.bind-dn")
    String bindDn;

    @ConfigProperty(name = "lab.ldap.senha")
    String senhaLdap;

    private volatile String versaoConhecida;

    /** Badge: lê o realm lab (público). Nunca falha. */
    public ResultadoDto<SaudeDto> saude() {
        long inicio = System.nanoTime();
        try {
            RespostaKeycloak resposta = keycloak.executar(RequisicaoKeycloak.get("/realms/" + Lab.REALM).semToken().aceitar(404));
            double latencia = RegistroChamadas.duracaoMs(inicio);
            if (versaoConhecida == null) {
                versaoConhecida = versao();
            }
            if (resposta.sucesso()) {
                return registro.resultado(new SaudeDto(EstadoServidorEnum.ATIVO.name(), versaoConhecida, latencia, "realm lab no ar"));
            }
            return registro.resultado(new SaudeDto(EstadoServidorEnum.DEGRADADO.name(), versaoConhecida, latencia,
                    "Keycloak no ar, mas o realm lab não existe: use Preparar"));
        } catch (DependenciaIndisponivelException e) {
            return registro.resultado(new SaudeDto(EstadoServidorEnum.INDISPONIVEL.name(), null,
                    RegistroChamadas.duracaoMs(inicio), e.getMessage()));
        }
    }

    /** Versão do servidor (silencioso: o badge consulta a cada 15 s). */
    private String versao() {
        try {
            RespostaKeycloak resposta = keycloak.executar(RequisicaoKeycloak.get("/admin/serverinfo").silenciosa());
            return resposta.sucesso() ? resposta.getCorpo().path("systemInfo").path("version").asString(null) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public ResultadoDto<StatusDto> status() {
        JsonNode servidor = keycloak.exigir(RequisicaoKeycloak.get("/admin/serverinfo")
                .cli(Lab.KCADM + " get serverinfo --fields systemInfo")).getCorpo();
        versaoConhecida = servidor.path("systemInfo").path("version").asString(null);

        JsonNode realm = admin.realmOuNulo();
        DiscoveryDto discovery = null;
        RealmResumoDto resumo = null;
        ContagensDto contagens = null;
        if (realm != null) {
            discovery = discovery(keycloak.exigir(RequisicaoKeycloak.get(Lab.DISCOVERY).semToken()).getCorpo());
            resumo = new RealmResumoDto(
                    realm.path("realm").asString(),
                    realm.path("displayName").asString(null),
                    realm.path("loginWithEmailAllowed").asBoolean(),
                    realm.path("registrationAllowed").asBoolean(),
                    realm.path("bruteForceProtected").asBoolean(),
                    realm.path("failureFactor").asInt(),
                    realm.path("passwordPolicy").asString(null),
                    realm.path("eventsEnabled").asBoolean(),
                    realm.path("adminEventsEnabled").asBoolean(),
                    realm.path("sslRequired").asString(null),
                    realm.path("accessTokenLifespan").asInt(),
                    realm.path("ssoSessionIdleTimeout").asInt(),
                    realm.path("smtpServer").path("from").asString(null));
            int clients = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients").consulta("briefRepresentation", "true"))
                    .getCorpo().size();
            int usuarios = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/count")).getCorpo().asInt();
            int grupos = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/groups/count")).getCorpo().path("count").asInt();
            contagens = new ContagensDto(clients, usuarios, grupos);
        }
        List<DependenciaDto> dependencias = new ArrayList<>();
        dependencias.add(new DependenciaDto("LLDAP (LDAP)", ldap.responde() ? EstadoServidorEnum.ATIVO.name()
                : EstadoServidorEnum.INDISPONIVEL.name(), ldap.url()));
        try {
            JsonNode info = mailpit.get("/api/v1/info");
            dependencias.add(new DependenciaDto("Mailpit", EstadoServidorEnum.ATIVO.name(),
                    "versão " + info.path("Version").asString("?") + ", " + info.path("Messages").asInt() + " mensagem(ns)"));
        } catch (RuntimeException e) {
            dependencias.add(new DependenciaDto("Mailpit", EstadoServidorEnum.INDISPONIVEL.name(), mailpit.url()));
        }
        return registro.resultado(new StatusDto(versaoConhecida, discovery, resumo, contagens, dependencias));
    }

    private static DiscoveryDto discovery(JsonNode documento) {
        return new DiscoveryDto(
                documento.path("issuer").asString(null),
                documento.path("authorization_endpoint").asString(null),
                documento.path("token_endpoint").asString(null),
                documento.path("jwks_uri").asString(null),
                documento.path("userinfo_endpoint").asString(null),
                documento.path("introspection_endpoint").asString(null),
                documento.path("revocation_endpoint").asString(null),
                documento.path("end_session_endpoint").asString(null),
                documento.path("device_authorization_endpoint").asString(null),
                JsonUtils.textos(documento, "grant_types_supported"),
                JsonUtils.textos(documento, "code_challenge_methods_supported"),
                JsonUtils.textos(documento, "scopes_supported"),
                documento);
    }

    public ResultadoDto<PreparacaoDto> preparar() {
        return registro.resultado(preparacao.preparar());
    }

    public ResultadoDto<PreparacaoDto> recriar() {
        return registro.resultado(preparacao.recriar());
    }

    /** Tudo o que se precisa para repetir os roteiros fora do lab. APENAS PARA ESTUDO. */
    public ResultadoDto<CredenciaisDto> credenciais() {
        String kc = keycloak.urlPublica();
        List<EnderecoDto> enderecos = List.of(
                new EnderecoDto("Frontend do lab", urlFrontend),
                new EnderecoDto("Console admin do Keycloak", kc + "/admin"),
                new EnderecoDto("Conta do usuário (realm lab)", kc + "/realms/" + Lab.REALM + "/account"),
                new EnderecoDto("Discovery document", kc + Lab.DISCOVERY),
                new EnderecoDto("Mailpit (caixa de e-mails)", urlMailpitPublica),
                new EnderecoDto("LLDAP (interface web)", urlLldapPublica),
                new EnderecoDto("Swagger UI do backend", "http://localhost:28280/q/swagger-ui"));
        List<UsuarioCredencialDto> usuarios = new ArrayList<>();
        Lab.USUARIOS.forEach(u -> usuarios.add(new UsuarioCredencialDto(u.usuario(), u.senha(), "LOCAL", "/" + u.grupo())));
        Lab.USUARIOS_LDAP.forEach(u -> usuarios.add(new UsuarioCredencialDto(u.usuario(), u.senha(), "LDAP",
                "diego".equals(u.usuario()) ? "/" + Lab.GRUPO_LDAP : null)));
        usuarios.add(new UsuarioCredencialDto("admin", senhaLdap, "LLDAP (admin do diretório)", null));
        List<ClienteCredencialDto> clients = List.of(
                new ClienteCredencialDto(Lab.CLIENT_SPA, "público (PKCE)", null),
                new ClienteCredencialDto(Lab.CLIENT_BFF, "confidencial", segredoBff),
                new ClienteCredencialDto(Lab.CLIENT_SERVICO, "confidencial (service account)", segredoServico),
                new ClienteCredencialDto(Lab.CLIENT_DISPOSITIVO, "público (device flow)", null),
                new ClienteCredencialDto(Lab.CLIENT_API, "confidencial (resource server)", segredoApi));
        List<String> comandos = List.of(
                Lab.KCADM + " config credentials --server " + kc + " --realm master --user " + usuarioAdmin + " --password " + senhaAdmin,
                Lab.KCADM + " get clients -r " + Lab.REALM + " --fields clientId,publicClient",
                "curl -s " + kc + Lab.DISCOVERY + " | jq",
                "curl -s -X POST " + kc + Lab.TOKEN + " -d grant_type=client_credentials -d client_id=" + Lab.CLIENT_SERVICO
                        + " -d client_secret=" + segredoServico + " | jq",
                "ldapsearch -x -H ldap://localhost:23890 -D \"" + bindDn + "\" -w " + senhaLdap
                        + " -b \"ou=people,dc=lab,dc=local\" \"(objectClass=person)\" uid mail");
        return registro.resultado(new CredenciaisDto(enderecos, usuarios, clients,
                new AdminCredencialDto(usuarioAdmin, senhaAdmin), comandos));
    }
}
