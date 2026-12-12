package br.gov.mt.pjc.keycloaklab.features.clients.services;

import br.gov.mt.pjc.keycloaklab.features.clients.dtos.ClienteDto;
import br.gov.mt.pjc.keycloaklab.features.clients.dtos.SegredoDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class ClientsService {

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    RegistroChamadas registro;

    @ConfigProperty(name = "lab.bff.client-secret")
    String segredoBff;

    @ConfigProperty(name = "lab.servico.client-secret")
    String segredoServico;

    @ConfigProperty(name = "lab.api.client-secret")
    String segredoApi;

    public ResultadoDto<List<ClienteDto>> listar() {
        JsonNode todos = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients")).getCorpo();
        List<ClienteDto> clients = new ArrayList<>();
        for (JsonNode cliente : todos.values()) {
            if (cliente.path("clientId").asString("").startsWith("lab-")) {
                clients.add(paraDto(cliente, null, null));
            }
        }
        return registro.resultado(clients);
    }

    public ResultadoDto<ClienteDto> buscar(String clientId) {
        return registro.resultado(detalhar(admin.cliente(clientId)));
    }

    /** Troca os redirect URIs (o roteiro remove o URI do callback para ver o "Invalid parameter: redirect_uri"). */
    public ResultadoDto<ClienteDto> redirectUris(String clientId, List<String> redirectUris) {
        JsonNode atual = admin.cliente(clientId);
        ObjectNode corpo = (ObjectNode) atual.deepCopy();
        var lista = corpo.putArray("redirectUris");
        redirectUris.forEach(uri -> lista.add(uri.trim()));
        String id = atual.path("id").asString();
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/clients/" + id).corpo(corpo));
        return registro.resultado(detalhar(keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + id)).getCorpo()));
    }

    public ResultadoDto<SegredoDto> segredo(String clientId) {
        String id = idConfidencial(clientId);
        JsonNode segredo = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + id + "/client-secret")).getCorpo();
        return registro.resultado(segredoDto(clientId, segredo.path("value").asString(null)));
    }

    /** Gera um segredo novo: quem usava o antigo passa a receber invalid_client / unauthorized_client. */
    public ResultadoDto<SegredoDto> rotacionar(String clientId) {
        String id = idConfidencial(clientId);
        JsonNode segredo = keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/clients/" + id + "/client-secret")).getCorpo();
        return registro.resultado(segredoDto(clientId, segredo.path("value").asString(null)));
    }

    /** Volta ao segredo fixo do lab (o backend usa esse valor para falar com o Keycloak). */
    public ResultadoDto<SegredoDto> restaurar(String clientId) {
        JsonNode atual = admin.cliente(clientId);
        if (atual.path("publicClient").asBoolean()) {
            throw new BadRequestException(clientId + " é público: não tem segredo.");
        }
        String segredo = segredoDoLab(clientId);
        ObjectNode corpo = (ObjectNode) atual.deepCopy();
        corpo.put("secret", segredo);
        String id = atual.path("id").asString();
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/clients/" + id).corpo(corpo)
                .cli(Lab.KCADM + " update clients/" + id + " -r " + Lab.REALM + " -s secret=" + segredo));
        return registro.resultado(segredoDto(clientId, segredo));
    }

    private String idConfidencial(String clientId) {
        JsonNode cliente = admin.cliente(clientId);
        if (cliente.path("publicClient").asBoolean()) {
            throw new BadRequestException(clientId + " é um client público: não tem segredo (por isso usa PKCE).");
        }
        return cliente.path("id").asString();
    }

    private SegredoDto segredoDto(String clientId, String segredo) {
        return new SegredoDto(clientId, segredo, segredo != null && segredo.equals(segredoDoLab(clientId)));
    }

    public String segredoDoLab(String clientId) {
        return switch (clientId) {
            case Lab.CLIENT_BFF -> segredoBff;
            case Lab.CLIENT_SERVICO -> segredoServico;
            case Lab.CLIENT_API -> segredoApi;
            default -> null;
        };
    }

    /** Representação + escopos padrão/opcionais (duas chamadas a mais). */
    private ClienteDto detalhar(JsonNode cliente) {
        String id = cliente.path("id").asString();
        List<String> padrao = nomes(keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + id + "/default-client-scopes")).getCorpo());
        List<String> opcionais = nomes(keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + id + "/optional-client-scopes")).getCorpo());
        return paraDto(cliente, padrao, opcionais);
    }

    private static List<String> nomes(JsonNode lista) {
        List<String> nomes = new ArrayList<>();
        lista.values().forEach(item -> nomes.add(item.path("name").asString()));
        nomes.sort(String::compareTo);
        return nomes;
    }

    public static ClienteDto paraDto(JsonNode c, List<String> escoposPadrao, List<String> escoposOpcionais) {
        JsonNode atributos = c.path("attributes");
        Map<String, String> attr = JsonUtils.mapa(atributos);
        String posLogout = attr.getOrDefault("post.logout.redirect.uris", "");
        return new ClienteDto(
                c.path("id").asString(),
                c.path("clientId").asString(),
                c.path("name").asString(null),
                c.path("description").asString(null),
                c.path("publicClient").asBoolean(),
                c.path("standardFlowEnabled").asBoolean(),
                c.path("directAccessGrantsEnabled").asBoolean(),
                c.path("serviceAccountsEnabled").asBoolean(),
                "true".equals(attr.get("oauth2.device.authorization.grant.enabled")),
                "true".equals(attr.get("standard.token.exchange.enabled")),
                attr.get("pkce.code.challenge.method"),
                JsonUtils.textos(c, "redirectUris"),
                JsonUtils.textos(c, "webOrigins"),
                posLogout.isBlank() ? List.of() : Arrays.asList(posLogout.split("##")),
                attr.get("backchannel.logout.url"),
                escoposPadrao,
                escoposOpcionais);
    }
}
