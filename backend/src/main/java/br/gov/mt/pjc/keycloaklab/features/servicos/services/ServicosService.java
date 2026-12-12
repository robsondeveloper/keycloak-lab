package br.gov.mt.pjc.keycloaklab.features.servicos.services;

import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.AudienciaDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.ChamadaApiDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.TokenServicoDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.TokenTrocadoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.services.PreparacaoService;
import br.gov.mt.pjc.keycloaklab.shared.api.ApiProtegidaClient;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.http.RespostaHttp;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.OidcLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

@ApplicationScoped
public class ServicosService {

    static final String TOKEN_EXCHANGE = "urn:ietf:params:oauth:grant-type:token-exchange";
    static final String TIPO_ACCESS_TOKEN = "urn:ietf:params:oauth:token-type:access_token";

    @Inject
    KeycloakClient keycloak;

    @Inject
    OidcLab oidc;

    @Inject
    AdminLab admin;

    @Inject
    ApiProtegidaClient api;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    /** Client credentials: o serviço se autentica com o próprio segredo, sem pessoa nenhuma. */
    public ResultadoDto<TokenServicoDto> token() {
        JsonNode resposta = keycloak.exigir(oidc.token(Lab.CLIENT_SERVICO, "grant_type", "client_credentials")).getCorpo();
        String token = resposta.path("access_token").asString();
        JsonNode claims = JwtUtils.payload(token);
        return registro.resultado(new TokenServicoDto(token, resposta.path("expires_in").asLong(), JwtUtils.audiencia(claims),
                claims.path("azp").asString(null), JwtUtils.papeisRealm(claims), JwtUtils.papeisCliente(claims, Lab.CLIENT_API), claims));
    }

    /** Chama a API protegida (o próprio backend) com o token dado, ou sem token. */
    public ResultadoDto<ChamadaApiDto> chamar(String metodo, String recurso, String token) {
        if ("POST".equals(metodo) && !"pedidos".equals(recurso)) {
            throw new BadRequestException("Só pedidos aceita POST: eu e relatorios são só leitura (GET).");
        }
        JsonNode corpo = "POST".equals(metodo) ? json.valueToTree(Map.of("produto", "Teclado mecânico", "quantidade", 1)) : null;
        RespostaHttp resposta = api.chamar(metodo, recurso, token, corpo);
        return registro.resultado(new ChamadaApiDto(metodo, recurso, resposta.getStatus(),
                resposta.getJson().isMissingNode() ? null : resposta.getJson(), resposta.cabecalho("www-authenticate")));
    }

    public ResultadoDto<AudienciaDto> audiencia() {
        return registro.resultado(new AudienciaDto(mapper() != null, Lab.SCOPE_AUDIENCIA, Lab.MAPPER_AUDIENCIA));
    }

    /** Remove ou recria o audience mapper do scope lab-api-audience. */
    public ResultadoDto<AudienciaDto> audiencia(boolean ligada) {
        String caminho = mappers();
        JsonNode mapper = mapper();
        if (ligada && mapper == null) {
            keycloak.exigir(RequisicaoKeycloak.post(caminho).corpo(PreparacaoService.mapperAudiencia()));
        } else if (!ligada && mapper != null) {
            keycloak.exigir(RequisicaoKeycloak.delete(caminho + "/" + mapper.path("id").asString()));
        }
        return registro.resultado(new AudienciaDto(ligada, Lab.SCOPE_AUDIENCIA, Lab.MAPPER_AUDIENCIA));
    }

    /**
     * Standard Token Exchange (RFC 8693, V2 do Keycloak): o lab-bff troca um token que recebeu por outro
     * com audiência mais restrita. O pedido é do client confidencial; o subject_token precisa ter sido
     * emitido para ele (ou tê-lo no aud).
     */
    public ResultadoDto<TokenTrocadoDto> trocar(String subjectToken, String audiencia) {
        JsonNode resposta = keycloak.exigir(oidc.token(Lab.CLIENT_BFF,
                "grant_type", TOKEN_EXCHANGE,
                "subject_token", subjectToken,
                "subject_token_type", TIPO_ACCESS_TOKEN,
                "requested_token_type", TIPO_ACCESS_TOKEN,
                "audience", audiencia == null || audiencia.isBlank() ? null : audiencia)).getCorpo();
        String token = resposta.path("access_token").asString();
        JsonNode claims = JwtUtils.payload(token);
        return registro.resultado(new TokenTrocadoDto(token, JwtUtils.audiencia(claims), claims.path("azp").asString(null), claims,
                resposta.path("issued_token_type").asString(null)));
    }

    private String mappers() {
        return Lab.ADMIN_REALM + "/client-scopes/" + admin.clientScope(Lab.SCOPE_AUDIENCIA).path("id").asString() + "/protocol-mappers/models";
    }

    private JsonNode mapper() {
        for (JsonNode mapper : keycloak.exigir(RequisicaoKeycloak.get(mappers())).getCorpo().values()) {
            if (Lab.MAPPER_AUDIENCIA.equals(mapper.path("name").asString())) {
                return mapper;
            }
        }
        return null;
    }
}
