package br.gov.mt.pjc.keycloaklab.features.autenticacao.services;

import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.AcaoRequeridaDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.CredencialDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.EmailDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.EmailResumoDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.EnvioEmailDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.ExecucaoDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.FluxoStepUpDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.ForcaBrutaDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.SegurancaUsuarioDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.mailpit.MailpitClient;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class AutenticacaoService {

    private static final Pattern LINK = Pattern.compile("https?://[^\\s\"'<>)]+");

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    MailpitClient mailpit;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    @ConfigProperty(name = "lab.frontend.url")
    String urlFrontend;

    /** execute-actions-email: o Keycloak manda um link (action token) e o backend lê a mensagem no Mailpit. */
    public ResultadoDto<EnvioEmailDto> acoesEmail(String usuario, List<String> acoes, Integer validade) {
        JsonNode encontrado = admin.usuario(usuario);
        String email = encontrado.path("email").asString(null);
        if (email == null) {
            throw new jakarta.ws.rs.BadRequestException("O usuário " + usuario + " não tem e-mail.");
        }
        Instant antes = Instant.now().minusSeconds(1);
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/users/" + encontrado.path("id").asString() + "/execute-actions-email")
                .consulta("client_id", Lab.CLIENT_SPA)
                .consulta("redirect_uri", urlFrontend + "/autenticacao")
                .consulta("lifespan", validade == null ? 600 : validade)
                .corpo(acoes));
        JsonNode mensagem = esperarMensagem(email, antes);
        EmailResumoDto resumo = mensagem == null ? null : resumo(mensagem);
        String link = null;
        if (mensagem != null) {
            EmailDto completo = email(mensagem.path("ID").asString());
            link = completo.getLinks().stream().filter(url -> url.contains("action-token")).findFirst()
                    .orElse(completo.getLinks().isEmpty() ? null : completo.getLinks().getFirst());
        }
        return registro.resultado(new EnvioEmailDto(usuario, email, acoes, resumo, link));
    }

    /** O SMTP é assíncrono para quem lê: consulta o Mailpit algumas vezes (só a última aparece no terminal). */
    private JsonNode esperarMensagem(String email, Instant depoisDe) {
        String caminho = "/api/v1/search?query=" + URLEncoder.encode("to:\"" + email + "\"", StandardCharsets.UTF_8) + "&limit=5";
        for (int tentativa = 1; tentativa <= 10; tentativa++) {
            JsonNode lista = tentativa < 10 ? mailpit.getSilencioso(caminho) : mailpit.get(caminho);
            for (JsonNode mensagem : lista.path("messages").values()) {
                Instant criada = JsonUtils.instante(mensagem, "Created");
                if (criada == null || !criada.isBefore(depoisDe)) {
                    if (tentativa < 10) {
                        mailpit.get(caminho);
                    }
                    return mensagem;
                }
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return null;
    }

    public ResultadoDto<List<EmailResumoDto>> emails(String para) {
        String caminho = para == null || para.isBlank() ? "/api/v1/messages?limit=50"
                : "/api/v1/search?query=" + URLEncoder.encode("to:\"" + para + "\"", StandardCharsets.UTF_8) + "&limit=50";
        List<EmailResumoDto> emails = new ArrayList<>();
        mailpit.get(caminho).path("messages").values().forEach(mensagem -> emails.add(resumo(mensagem)));
        return registro.resultado(emails);
    }

    public ResultadoDto<EmailDto> detalheEmail(String id) {
        return registro.resultado(email(id));
    }

    public ResultadoDto<RemocaoDto> limparEmails() {
        mailpit.delete("/api/v1/messages");
        return registro.resultado(new RemocaoDto("caixa do Mailpit", true));
    }

    private EmailDto email(String id) {
        JsonNode m = mailpit.get("/api/v1/message/" + id);
        String texto = m.path("Text").asString("");
        LinkedHashSet<String> links = new LinkedHashSet<>();
        Matcher matcher = LINK.matcher(texto + " " + m.path("HTML").asString(""));
        while (matcher.find()) {
            links.add(matcher.group().replace("&amp;", "&"));
        }
        return new EmailDto(m.path("ID").asString(), endereco(m.path("From")), enderecos(m.path("To")), m.path("Subject").asString(null),
                JsonUtils.instante(m, "Date"), texto.length() > 160 ? texto.substring(0, 160).strip() + "…" : texto.strip(), texto,
                new ArrayList<>(links));
    }

    private EmailResumoDto resumo(JsonNode m) {
        return new EmailResumoDto(m.path("ID").asString(), endereco(m.path("From")), enderecos(m.path("To")), m.path("Subject").asString(null),
                JsonUtils.instante(m, "Created"), m.path("Snippet").asString(null));
    }

    private static String endereco(JsonNode no) {
        return no.path("Address").asString(null);
    }

    private static List<String> enderecos(JsonNode lista) {
        List<String> enderecos = new ArrayList<>();
        lista.values().forEach(item -> enderecos.add(item.path("Address").asString()));
        return enderecos;
    }

    // ---------------------------------------------------------------------------------------------
    // Força bruta
    // ---------------------------------------------------------------------------------------------

    public ResultadoDto<ForcaBrutaDto> forcaBruta(String usuario) {
        return registro.resultado(estadoForcaBruta(usuario, admin.usuario(usuario).path("id").asString()));
    }

    public ResultadoDto<ForcaBrutaDto> desbloquear(String usuario) {
        String id = admin.usuario(usuario).path("id").asString();
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/attack-detection/brute-force/users/" + id));
        return registro.resultado(estadoForcaBruta(usuario, id));
    }

    private ForcaBrutaDto estadoForcaBruta(String usuario, String id) {
        JsonNode estado = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/attack-detection/brute-force/users/" + id)).getCorpo();
        long ultima = estado.path("lastFailure").asLong(0);
        return new ForcaBrutaDto(usuario, estado.path("disabled").asBoolean(), estado.path("numFailures").asInt(),
                ultima > 0 ? Instant.ofEpochMilli(ultima) : null,
                "n/a".equals(estado.path("lastIPFailure").asString("n/a")) ? null : estado.path("lastIPFailure").asString());
    }

    // ---------------------------------------------------------------------------------------------
    // Ações requeridas e credenciais
    // ---------------------------------------------------------------------------------------------

    public ResultadoDto<List<AcaoRequeridaDto>> acoesRequeridas() {
        List<AcaoRequeridaDto> acoes = new ArrayList<>();
        keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/authentication/required-actions")).getCorpo().values()
                .forEach(acao -> acoes.add(acao(acao)));
        return registro.resultado(acoes);
    }

    public ResultadoDto<AcaoRequeridaDto> acaoRequerida(String alias, boolean habilitada, Boolean padrao) {
        String caminho = Lab.ADMIN_REALM + "/authentication/required-actions/" + alias;
        ObjectNode acao = (ObjectNode) keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo().deepCopy();
        acao.put("enabled", habilitada);
        if (padrao != null) {
            acao.put("defaultAction", padrao);
        }
        keycloak.exigir(RequisicaoKeycloak.put(caminho).corpo(acao));
        return registro.resultado(acao(keycloak.exigir(RequisicaoKeycloak.get(caminho)).getCorpo()));
    }

    private static AcaoRequeridaDto acao(JsonNode acao) {
        return new AcaoRequeridaDto(acao.path("alias").asString(), acao.path("name").asString(null), acao.path("enabled").asBoolean(),
                acao.path("defaultAction").asBoolean(), acao.path("priority").asInt());
    }

    public ResultadoDto<SegurancaUsuarioDto> seguranca(String usuario) {
        return registro.resultado(segurancaUsuario(admin.usuario(usuario)));
    }

    public ResultadoDto<SegurancaUsuarioDto> definirAcoes(String usuario, List<String> acoes) {
        ObjectNode representacao = (ObjectNode) admin.usuario(usuario).deepCopy();
        String id = representacao.path("id").asString();
        // A representação inteira volta no PUT: com o user profile, atributos omitidos seriam apagados
        ObjectNode corpo = representacao;
        corpo.set("requiredActions", json.valueToTree(acoes));
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/users/" + id).corpo(corpo));
        return registro.resultado(segurancaUsuario(admin.usuarioPorId(id)));
    }

    public ResultadoDto<SegurancaUsuarioDto> removerCredencial(String usuario, String idCredencial) {
        String id = admin.usuario(usuario).path("id").asString();
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/users/" + id + "/credentials/" + idCredencial));
        return registro.resultado(segurancaUsuario(admin.usuarioPorId(id)));
    }

    private SegurancaUsuarioDto segurancaUsuario(JsonNode usuario) {
        String id = usuario.path("id").asString();
        List<CredencialDto> credenciais = new ArrayList<>();
        keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/" + id + "/credentials")).getCorpo().values()
                .forEach(c -> credenciais.add(new CredencialDto(c.path("id").asString(), c.path("type").asString(),
                        c.path("userLabel").asString(null), JsonUtils.instante(c, "createdDate"))));
        return new SegurancaUsuarioDto(usuario.path("username").asString(), id, JsonUtils.textos(usuario, "requiredActions"), credenciais);
    }

    // ---------------------------------------------------------------------------------------------
    // Step-up
    // ---------------------------------------------------------------------------------------------

    public ResultadoDto<FluxoStepUpDto> stepUp() {
        String idFluxo = null;
        for (JsonNode fluxo : keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/authentication/flows")).getCorpo().values()) {
            if (Lab.FLUXO_STEP_UP.equals(fluxo.path("alias").asString())) {
                idFluxo = fluxo.path("id").asString();
            }
        }
        if (idFluxo == null) {
            throw new NotFoundException("O fluxo " + Lab.FLUXO_STEP_UP + " não existe. Use Preparar na tela Início.");
        }
        List<ExecucaoDto> execucoes = new ArrayList<>();
        keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/authentication/flows/" + Lab.FLUXO_STEP_UP + "/executions"))
                .getCorpo().values().forEach(e -> execucoes.add(new ExecucaoDto(e.path("level").asInt(), e.path("displayName").asString(null),
                        e.path("providerId").asString(e.path("authenticationFlow").asBoolean() ? "subfluxo" : null), e.path("requirement").asString())));
        List<String> usadoPor = new ArrayList<>();
        Map<String, Integer> mapa = new LinkedHashMap<>();
        for (String clientId : List.of(Lab.CLIENT_SPA, Lab.CLIENT_BFF)) {
            JsonNode cliente = admin.cliente(clientId);
            if (idFluxo.equals(cliente.path("authenticationFlowBindingOverrides").path("browser").asString(null))) {
                usadoPor.add(clientId);
                String acr = cliente.path("attributes").path("acr.loa.map").asString(null);
                if (acr != null && !acr.isBlank()) {
                    json.readTree(acr).properties().forEach(campo -> mapa.put(campo.getKey(), campo.getValue().asInt()));
                }
            }
        }
        return registro.resultado(new FluxoStepUpDto(Lab.FLUXO_STEP_UP, usadoPor, mapa, execucoes));
    }
}
