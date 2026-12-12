package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.keycloaklab.shared.http.PedidoHttp;
import br.gov.mt.pjc.keycloaklab.shared.util.CliUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Cliente HTTP do Keycloak: protocolo OIDC ({@code /realms/lab/protocol/openid-connect/*}) e Admin REST
 * API ({@code /admin/realms/...}). Não há SDK: tudo é HTTP + JSON (ou formulário, nos endpoints OAuth).
 *
 * <p>Cada chamada é registrada (via {@link HttpInstrumentado}) com a CLI equivalente: {@code kcadm.sh}
 * para a Admin API e {@code curl} para o protocolo, sempre com o endereço público (localhost:28400).
 */
@ApplicationScoped
public class KeycloakClient {

    private static final Logger LOG = Logger.getLogger(KeycloakClient.class);
    private static final String SERVICO = "Keycloak";

    @ConfigProperty(name = "keycloak.url")
    String url;

    @ConfigProperty(name = "keycloak.url-publica")
    String urlPublica;

    @ConfigProperty(name = "keycloak.timeout")
    Duration timeout;

    @ConfigProperty(name = "lab.admin.usuario")
    String usuarioAdmin;

    @ConfigProperty(name = "lab.admin.senha")
    String senhaAdmin;

    @Inject
    HttpInstrumentado http;

    @Inject
    JsonMapper json;

    private volatile String tokenAdmin;
    private volatile long tokenAdminExpiraEmNanos;

    /** URL do canal de trás (rede interna no compose). */
    public String url() {
        return url;
    }

    /** URL que o navegador usa (sempre http://localhost:28400). */
    public String urlPublica() {
        return urlPublica;
    }

    /**
     * Executa a chamada e devolve a resposta qualquer que seja o status HTTP. Chamadas à Admin API que
     * voltam 401 (token do admin expirado) são repetidas uma vez com um token novo.
     */
    public RespostaKeycloak executar(RequisicaoKeycloak requisicao) {
        RespostaKeycloak resposta = enviar(requisicao);
        if (resposta.getStatus() == 401 && requisicao.isUsarTokenAdmin()) {
            LOG.debug("Token do admin recusado: obtendo outro e repetindo a chamada");
            invalidarTokenAdmin();
            resposta = enviar(requisicao);
        }
        return resposta;
    }

    /**
     * Executa e exige sucesso (2xx ou um dos status aceitos).
     *
     * @throws KeycloakException com o status e a mensagem do Keycloak
     */
    public RespostaKeycloak exigir(RequisicaoKeycloak requisicao) {
        RespostaKeycloak resposta = executar(requisicao);
        if (!resposta.sucesso() && !requisicao.getStatusAceitos().contains(resposta.getStatus())) {
            throw new KeycloakException(resposta.getStatus(), resposta.mensagemErro(),
                    requisicao.getCaminho(), resposta.erroOauth());
        }
        return resposta;
    }

    /** Monta a chamada (mascarada) sem registrá-la: usada para a linha do tempo do fluxo de código. */
    public ChamadaDto chamadaNavegador(String urlCompleta, String caminho, Integer status, String descricao) {
        return new ChamadaDto(ChamadaDto.ALVO_NAVEGADOR, urlCompleta, "GET", caminho, status, 0,
                "navegador", List.of(), null, descricao, null);
    }

    private RespostaKeycloak enviar(RequisicaoKeycloak requisicao) {
        String token = requisicao.isUsarTokenAdmin() ? tokenAdmin() : requisicao.getToken();
        PedidoHttp.PedidoHttpBuilder pedido = PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_KEYCLOAK)
                .servico(SERVICO)
                .metodo(requisicao.getMetodo())
                .url(url + requisicao.getCaminho())
                .caminho(requisicao.getCaminho())
                .identidade(requisicao.getIdentidade())
                .timeout(timeout)
                .registrada(requisicao.isRegistrada())
                .statusAceitos(requisicao.getStatusAceitos())
                .cabecalho("Accept", "application/json");
        if (token != null && !token.isBlank()) {
            pedido.cabecalho("Authorization", "Bearer " + token);
        }
        requisicao.getCabecalhos().forEach(pedido::cabecalho);
        JsonNode corpoJson = null;
        if (requisicao.temFormulario()) {
            pedido.formulario(true).corpo(codificar(requisicao.getFormulario()));
        } else if (requisicao.getCorpo() != null) {
            corpoJson = json.valueToTree(requisicao.getCorpo());
            pedido.corpo(json.writeValueAsString(corpoJson));
        }
        pedido.cli(requisicao.getCli() != null ? requisicao.getCli() : cliPadrao(requisicao, corpoJson,
                requisicao.isUsarTokenAdmin() ? null : token));
        return new RespostaKeycloak(http.executar(pedido.build()));
    }

    private String cliPadrao(RequisicaoKeycloak requisicao, JsonNode corpoJson, String token) {
        if (requisicao.admin() && requisicao.isUsarTokenAdmin()) {
            return CliUtils.kcadm(requisicao.getMetodo(), requisicao.getCaminho(), corpoJson);
        }
        String urlCli = urlPublica + requisicao.getCaminho();
        List<String> cabecalhos = new ArrayList<>(CliUtils.bearer(token));
        if (requisicao.temFormulario()) {
            return CliUtils.curlFormulario(urlCli, requisicao.getFormulario(), cabecalhos);
        }
        return CliUtils.curl(requisicao.getMetodo(), urlCli, cabecalhos, corpoJson);
    }

    /**
     * Token do admin temporário no realm master, pelo client {@code admin-cli} (grant password). É o que
     * o {@code kcadm.sh config credentials} faz. Guardado até 10 s antes de expirar.
     */
    public synchronized String tokenAdmin() {
        if (tokenAdmin != null && System.nanoTime() < tokenAdminExpiraEmNanos) {
            return tokenAdmin;
        }
        RequisicaoKeycloak login = RequisicaoKeycloak.post("/realms/" + Lab.REALM_MASTER + "/protocol/openid-connect/token")
                .formulario("grant_type", "password")
                .formulario("client_id", "admin-cli")
                .formulario("username", usuarioAdmin)
                .formulario("password", senhaAdmin)
                .identidade(RequisicaoKeycloak.IDENTIDADE_ADMIN)
                .cli(Lab.KCADM + " config credentials --server " + urlPublica + " --realm master --user "
                        + usuarioAdmin + " --password ••••");
        RespostaKeycloak resposta = enviar(login);
        if (!resposta.sucesso()) {
            throw new KeycloakException(resposta.getStatus(),
                    "Não foi possível obter o token do admin no realm master: " + resposta.mensagemErro(),
                    login.getCaminho(), resposta.erroOauth());
        }
        long expiraEm = resposta.getCorpo().path("expires_in").asLong(60);
        tokenAdmin = resposta.getCorpo().path("access_token").asString();
        tokenAdminExpiraEmNanos = System.nanoTime() + Duration.ofSeconds(Math.max(5, expiraEm - 10)).toNanos();
        return tokenAdmin;
    }

    public synchronized void invalidarTokenAdmin() {
        tokenAdmin = null;
    }

    /** Responde algo (qualquer status)? Usado pelo health check e pela espera na subida. */
    public boolean responde() {
        try {
            enviar(RequisicaoKeycloak.get("/realms/" + Lab.REALM_MASTER).semToken().silenciosa());
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static String codificar(Map<String, String> formulario) {
        return formulario.entrySet().stream()
                .map(campo -> URLEncoder.encode(campo.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(campo.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }
}
