package br.gov.mt.pjc.keycloaklab.features.eventos.services;

import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.EventoAdminDto;
import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.EventoLoginDto;
import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.SessaoDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class EventosService {

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    RegistroChamadas registro;

    /** id do usuário → nome, para mostrar quem fez cada operação (admins vivem no realm master). */
    private final Map<String, String> nomes = new ConcurrentHashMap<>();

    public ResultadoDto<List<EventoLoginDto>> login(String tipo, String usuario, int max) {
        RequisicaoKeycloak requisicao = RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/events").consulta("max", max);
        if (tipo != null && !tipo.isBlank()) {
            requisicao.consulta("type", tipo);
        }
        if (usuario != null && !usuario.isBlank()) {
            requisicao.consulta("user", admin.usuario(usuario).path("id").asString());
        }
        List<EventoLoginDto> eventos = new ArrayList<>();
        for (JsonNode e : keycloak.exigir(requisicao).getCorpo().values()) {
            Map<String, String> detalhes = JsonUtils.mapa(e.path("details"));
            String nome = detalhes.getOrDefault("username", nome(Lab.REALM, e.path("userId").asString(null)));
            eventos.add(new EventoLoginDto(instante(e.path("time")), e.path("type").asString(), nome, e.path("clientId").asString(null),
                    e.path("ipAddress").asString(null), e.path("sessionId").asString(null), e.path("error").asString(null), detalhes));
        }
        return registro.resultado(eventos);
    }

    public ResultadoDto<List<EventoAdminDto>> admin(int max) {
        List<EventoAdminDto> eventos = new ArrayList<>();
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/admin-events").consulta("max", max)).getCorpo();
        for (JsonNode e : lista.values()) {
            JsonNode autor = e.path("authDetails");
            eventos.add(new EventoAdminDto(instante(e.path("time")), e.path("operationType").asString(), e.path("resourceType").asString(null),
                    e.path("resourcePath").asString(null), autor(autor.path("userId").asString(null)),
                    autor.path("ipAddress").asString(null), e.path("representation").asString(null), e.path("error").asString(null)));
        }
        return registro.resultado(eventos);
    }

    /** Sessões ativas que passaram pelos clients interativos do lab (uma consulta por client). */
    public ResultadoDto<List<SessaoDto>> sessoes() {
        Map<String, SessaoDto> sessoes = new LinkedHashMap<>();
        for (String clientId : Lab.CLIENTS_INTERATIVOS) {
            String id = admin.idCliente(clientId);
            for (JsonNode s : keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + id + "/user-sessions")).getCorpo().values()) {
                SessaoDto sessao = sessoes.computeIfAbsent(s.path("id").asString(), chave -> new SessaoDto(chave,
                        s.path("username").asString(null), s.path("ipAddress").asString(null), instante(s.path("start")),
                        instante(s.path("lastAccess")), new ArrayList<>()));
                TreeSet<String> clients = new TreeSet<>(sessao.getClients());
                s.path("clients").values().forEach(nome -> clients.add(nome.asString()));
                sessao.setClients(new ArrayList<>(clients));
            }
        }
        List<SessaoDto> lista = new ArrayList<>(sessoes.values());
        lista.sort(Comparator.comparing(SessaoDto::getUltimoAcesso, Comparator.nullsLast(Comparator.reverseOrder())));
        return registro.resultado(lista);
    }

    /** Derruba a sessão: o Keycloak avisa os clients com backchannel logout configurado (lab-bff). */
    public ResultadoDto<RemocaoDto> encerrarSessao(String id) {
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/sessions/" + id));
        return registro.resultado(new RemocaoDto(id, true));
    }

    public ResultadoDto<RemocaoDto> logoutUsuario(String usuario) {
        String id = admin.usuario(usuario).path("id").asString();
        keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/users/" + id + "/logout"));
        return registro.resultado(new RemocaoDto(usuario, true));
    }

    /** O authDetails traz o id do realm, não o nome: o admin do lab vive no master, quem mais no lab. */
    private String autor(String id) {
        String nome = nome(Lab.REALM_MASTER, id);
        return nome != null && nome.equals(id) ? nome(Lab.REALM, id) : nome;
    }

    private String nome(String realm, String id) {
        if (id == null) {
            return null;
        }
        return nomes.computeIfAbsent(realm + "/" + id, chave -> {
            try {
                RespostaKeycloak resposta = keycloak.executar(RequisicaoKeycloak.get("/admin/realms/" + realm + "/users/" + id).silenciosa());
                return resposta.sucesso() ? resposta.getCorpo().path("username").asString(id) : id;
            } catch (RuntimeException e) {
                return id;
            }
        });
    }

    private static Instant instante(JsonNode milissegundos) {
        return milissegundos.isNumber() ? Instant.ofEpochMilli(milissegundos.asLong()) : null;
    }
}
