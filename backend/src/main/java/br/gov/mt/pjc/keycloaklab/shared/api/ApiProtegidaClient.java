package br.gov.mt.pjc.keycloaklab.shared.api;

import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.keycloaklab.shared.http.PedidoHttp;
import br.gov.mt.pjc.keycloaklab.shared.http.RespostaHttp;
import br.gov.mt.pjc.keycloaklab.shared.util.CliUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.MascaraUtils;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.vertx.http.HttpServer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.ConfigProvider;
import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * O backend chamando a PRÓPRIA API protegida ({@code /v1/protegido/*}) por HTTP, como faria qualquer
 * outro serviço. Assim o 401/403 do quarkus-oidc aparece no terminal, com o curl equivalente.
 */
@ApplicationScoped
public class ApiProtegidaClient {

    private static final String PREFIXO = "/v1/protegido/";

    @Inject
    HttpInstrumentado http;

    @Inject
    Instance<HttpServer> servidor;

    public RespostaHttp chamar(String metodo, String recurso, String token, JsonNode corpo) {
        String caminho = PREFIXO + recurso;
        PedidoHttp.PedidoHttpBuilder pedido = PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_API)
                .servico("backend")
                .metodo(metodo)
                .url("http://localhost:" + porta() + caminho)
                .caminho(caminho)
                .identidade(identidade(token))
                .cabecalho("Accept", "application/json")
                .cli(CliUtils.curl(metodo, "http://localhost:28280" + caminho, CliUtils.bearer(token), corpo))
                // 401 e 403 são o assunto da aula, não erros do lab
                .aceitar(401)
                .aceitar(403);
        if (token != null && !token.isBlank()) {
            pedido.cabecalho("Authorization", "Bearer " + token);
        }
        if (corpo != null) {
            pedido.corpo(corpo.toString());
        }
        return http.executar(pedido.build());
    }

    private static String identidade(String token) {
        if (token == null || token.isBlank()) {
            return "sem token";
        }
        JsonNode payload = JwtUtils.payload(token);
        String quem = payload.path("preferred_username").asString(payload.path("azp").asString(null));
        return "token " + MascaraUtils.mascarar(token) + (quem != null ? " (" + quem + ")" : "");
    }

    /** Porta em que este backend escuta (nos testes, a porta aleatória escolhida pelo Quarkus). */
    private int porta() {
        if (servidor.isResolvable()) {
            try {
                int porta = servidor.get().getPort();
                if (porta > 0) {
                    return porta;
                }
            } catch (RuntimeException ignorado) {
                // servidor ainda subindo: cai na configuração
            }
        }
        var config = ConfigProvider.getConfig();
        if (LaunchMode.current() == LaunchMode.TEST) {
            String propriedade = System.getProperty("quarkus.http.test-port");
            if (propriedade != null && !"0".equals(propriedade)) {
                return Integer.parseInt(propriedade);
            }
            return config.getOptionalValue("quarkus.http.test-port", Integer.class).filter(p -> p > 0).orElse(8081);
        }
        return config.getOptionalValue("quarkus.http.port", Integer.class).orElse(28280);
    }
}
