package br.gov.mt.pjc.keycloaklab.shared.lldap;

import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.keycloaklab.shared.http.PedidoHttp;
import br.gov.mt.pjc.keycloaklab.shared.http.RespostaHttp;
import br.gov.mt.pjc.keycloaklab.shared.util.CliUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * API GraphQL do LLDAP, usada só no preparar/recriar para criar e apagar usuários e grupos do
 * diretório. Autentica com {@code POST /auth/simple/login} (JWT do admin do LLDAP, válido por 1 dia).
 */
@ApplicationScoped
public class LldapClient {

    private static final String SERVICO = "LLDAP";
    private static final String IDENTIDADE = "admin (lldap)";

    @ConfigProperty(name = "lab.lldap.url")
    String url;

    @ConfigProperty(name = "lab.lldap.url-publica")
    String urlPublica;

    @ConfigProperty(name = "lab.ldap.senha")
    String senhaAdmin;

    @Inject
    HttpInstrumentado http;

    @Inject
    JsonMapper json;

    private volatile String token;
    private volatile long tokenExpiraEmNanos;

    public String url() {
        return url;
    }

    /**
     * Executa uma operação GraphQL e devolve {@code data}. Erros GraphQL (HTTP 200 com {@code errors})
     * viram {@link LldapException}.
     */
    public JsonNode graphql(String operacao, String consulta, Map<String, Object> variaveis) {
        ObjectNode corpo = json.createObjectNode();
        corpo.put("query", consulta);
        corpo.set("variables", json.valueToTree(variaveis == null ? Map.of() : variaveis));
        String tokenAtual = token();
        RespostaHttp resposta = http.executar(PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_LLDAP)
                .servico(SERVICO)
                .metodo("POST")
                .url(url + "/api/graphql")
                .caminho("/api/graphql (" + operacao + ")")
                .identidade(IDENTIDADE)
                .cabecalho("Authorization", "Bearer " + tokenAtual)
                .cabecalho("Content-Type", "application/json")
                .corpo(json.writeValueAsString(corpo))
                .cli(CliUtils.curl("POST", urlPublica + "/api/graphql", CliUtils.bearer(tokenAtual), corpo))
                .build());
        if (resposta.getStatus() == 401) {
            token = null;
        }
        JsonNode erros = resposta.getJson().path("errors");
        if (!resposta.sucesso() || (erros.isArray() && !erros.isEmpty())) {
            throw new LldapException(HttpInstrumentado.mensagemErro(resposta));
        }
        return resposta.getJson().path("data");
    }

    private synchronized String token() {
        if (token != null && System.nanoTime() < tokenExpiraEmNanos) {
            return token;
        }
        ObjectNode corpo = json.createObjectNode();
        corpo.put("username", "admin");
        corpo.put("password", senhaAdmin);
        RespostaHttp resposta = http.executar(PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_LLDAP)
                .servico(SERVICO)
                .metodo("POST")
                .url(url + "/auth/simple/login")
                .caminho("/auth/simple/login")
                .identidade(IDENTIDADE)
                .cabecalho("Content-Type", "application/json")
                .corpo(json.writeValueAsString(corpo))
                .cli(CliUtils.curl("POST", urlPublica + "/auth/simple/login", List.of(), corpo))
                .build());
        if (!resposta.sucesso()) {
            throw new LldapException("Login no LLDAP recusado: " + HttpInstrumentado.mensagemErro(resposta));
        }
        token = resposta.getJson().path("token").asString();
        tokenExpiraEmNanos = System.nanoTime() + Duration.ofHours(12).toNanos();
        return token;
    }

    /** Erro devolvido pela API do LLDAP (GraphQL ou login). */
    public static class LldapException extends RuntimeException {
        public LldapException(String mensagem) {
            super(mensagem);
        }
    }
}
