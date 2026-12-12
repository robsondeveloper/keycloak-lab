package br.gov.mt.pjc.keycloaklab.features.console.services;

import br.gov.mt.pjc.keycloaklab.features.console.dtos.ConsoleDto;
import br.gov.mt.pjc.keycloaklab.features.console.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Acesso livre à Admin REST API e aos endpoints de protocolo: o mesmo que um curl com o token do admin
 * (ou com um token colado). Algumas operações que destruiriam o laboratório ficam bloqueadas.
 */
@ApplicationScoped
public class ConsoleService {

    private static final Pattern REALM_INTEIRO = Pattern.compile("^/admin/realms/[^/?]+/?(\\?.*)?$");
    private static final Pattern MASTER = Pattern.compile("^/admin/realms/master(/.*|\\?.*)?$");
    private static final Pattern CRIAR_REALM = Pattern.compile("^/admin/realms/?(\\?.*)?$");
    private static final Pattern IMPORTACAO = Pattern.compile("^/admin/realms/[^/?]+/partial-import.*");

    @Inject
    KeycloakClient keycloak;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<ConsoleDto> executar(ConsoleRequestDto pedido) {
        String metodo = pedido.getMetodo();
        String caminho = pedido.getCaminho().trim();
        bloquear(metodo, caminho);
        RequisicaoKeycloak requisicao = RequisicaoKeycloak.de(metodo, caminho).aceitar(400, 401, 403, 404, 405, 409, 415, 500, 501);
        if (pedido.getToken() != null && !pedido.getToken().isBlank()) {
            requisicao.token(pedido.getToken().trim());
        } else if (!caminho.startsWith("/admin/")) {
            requisicao.semToken();
        }
        String corpo = pedido.getCorpo();
        if (corpo != null && !corpo.isBlank()) {
            if ("FORM".equals(pedido.getFormato())) {
                formulario(requisicao, corpo.trim());
            } else {
                requisicao.corpo(corpoJson(corpo));
            }
        }
        RespostaKeycloak resposta = keycloak.executar(requisicao);
        JsonNode conteudo = resposta.getCorpo();
        if (conteudo == null || conteudo.isMissingNode()) {
            String texto = resposta.getTexto();
            conteudo = texto == null || texto.isBlank() ? null : json.getNodeFactory().stringNode(texto);
        }
        return registro.resultado(new ConsoleDto(resposta.getStatus(), conteudo, resposta.sucesso() ? null : resposta.mensagemErro()));
    }

    static void bloquear(String metodo, String caminho) {
        if (caminho.contains("..") || caminho.contains("//")) {
            throw new BadRequestException("Caminho inválido: sem .. nem //.");
        }
        if (!caminho.startsWith("/admin/") && !caminho.startsWith("/realms/")) {
            throw new BadRequestException("O console só chama /admin/... (Admin REST API) e /realms/... (protocolo).");
        }
        if ("DELETE".equals(metodo) && REALM_INTEIRO.matcher(caminho).matches()) {
            throw new BadRequestException("O console do lab não apaga realms: use Recriar na tela Início (apaga e prepara o realm lab de novo).");
        }
        if (!"GET".equals(metodo) && MASTER.matcher(caminho).matches()) {
            throw new BadRequestException("O realm master é do administrador do servidor: o console só lê (GET) nele.");
        }
        if ("POST".equals(metodo) && CRIAR_REALM.matcher(caminho).matches()) {
            throw new BadRequestException("O lab trabalha só no realm lab: criar realms fica para o console admin (http://localhost:28400/admin).");
        }
        if (IMPORTACAO.matcher(caminho).matches()) {
            throw new BadRequestException("partial-import sobrescreveria o realm do lab: use Preparar ou Recriar na tela Início.");
        }
    }

    private static void formulario(RequisicaoKeycloak requisicao, String corpo) {
        for (String par : corpo.split("&")) {
            if (par.isBlank()) {
                continue;
            }
            int igual = par.indexOf('=');
            String nome = URLDecoder.decode(igual < 0 ? par : par.substring(0, igual), StandardCharsets.UTF_8);
            String valor = igual < 0 ? "" : URLDecoder.decode(par.substring(igual + 1), StandardCharsets.UTF_8);
            requisicao.formulario(nome, valor);
        }
    }

    private JsonNode corpoJson(String corpo) {
        try {
            JsonNode no = json.readTree(corpo);
            if (!no.isObject() && !no.isArray()) {
                throw new BadRequestException("O corpo precisa ser um objeto ou uma lista JSON, ex.: {\"enabled\": true}");
            }
            return no;
        } catch (JacksonException e) {
            throw new BadRequestException("O corpo não é um JSON válido: " + e.getOriginalMessage());
        }
    }
}
