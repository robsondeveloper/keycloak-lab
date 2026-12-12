package br.gov.mt.pjc.keycloaklab.shared.mailpit;

import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.keycloaklab.shared.http.PedidoHttp;
import br.gov.mt.pjc.keycloaklab.shared.http.RespostaHttp;
import br.gov.mt.pjc.keycloaklab.shared.util.CliUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * API REST do Mailpit (o SMTP falso do lab): {@code GET /api/v1/messages}, {@code /api/v1/search},
 * {@code /api/v1/message/{id}}. Nenhuma autenticação, porque é um laboratório.
 */
@ApplicationScoped
public class MailpitClient {

    private static final String SERVICO = "Mailpit";

    @ConfigProperty(name = "lab.mailpit.url")
    String url;

    @ConfigProperty(name = "lab.mailpit.url-publica")
    String urlPublica;

    @Inject
    HttpInstrumentado http;

    public String url() {
        return url;
    }

    public JsonNode get(String caminho) {
        return exigir("GET", caminho, true);
    }

    public JsonNode getSilencioso(String caminho) {
        return exigir("GET", caminho, false);
    }

    public void delete(String caminho) {
        exigir("DELETE", caminho, true);
    }

    private JsonNode exigir(String metodo, String caminho, boolean registrada) {
        RespostaHttp resposta = http.executar(PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_MAILPIT)
                .servico(SERVICO)
                .metodo(metodo)
                .url(url + caminho)
                .caminho(caminho)
                .identidade("sem autenticação")
                .cabecalho("Accept", "application/json")
                .cli(CliUtils.curl(metodo, urlPublica + caminho, List.of(), null))
                .registrada(registrada)
                .aceitar(404)
                .build());
        if (resposta.getStatus() == 404) {
            throw new NotFoundException("Não encontrado no Mailpit: " + caminho);
        }
        if (!resposta.sucesso()) {
            throw new IllegalStateException("O Mailpit respondeu " + HttpInstrumentado.mensagemErro(resposta));
        }
        return resposta.getJson();
    }
}
