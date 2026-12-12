package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

/**
 * Consultas da Admin API usadas por várias telas: achar um client pelo clientId, um usuário pelo
 * nome, um grupo, um papel ou um client scope. Cada consulta é uma chamada registrada no terminal.
 */
@ApplicationScoped
public class AdminLab {

    @Inject
    KeycloakClient keycloak;

    /** Representação do client (GET clients?clientId=), ou null se não existir. */
    public JsonNode clienteOuNulo(String clientId) {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients")
                .consulta("clientId", clientId)).getCorpo();
        return lista.isArray() && !lista.isEmpty() ? lista.get(0) : null;
    }

    public JsonNode cliente(String clientId) {
        JsonNode cliente = clienteOuNulo(clientId);
        if (cliente == null) {
            throw new NotFoundException("O client " + clientId + " não existe no realm lab. Use Preparar na tela Início.");
        }
        return cliente;
    }

    /** UUID interno do client (as rotas da Admin API usam o id, não o clientId). */
    public String idCliente(String clientId) {
        return cliente(clientId).path("id").asString();
    }

    /** Usuário pelo nome exato (GET users?username=&exact=true), ou null. */
    public JsonNode usuarioOuNulo(String usuario) {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users")
                .consulta("username", usuario).consulta("exact", "true")).getCorpo();
        return lista.isArray() && !lista.isEmpty() ? lista.get(0) : null;
    }

    public JsonNode usuario(String usuario) {
        JsonNode encontrado = usuarioOuNulo(usuario);
        if (encontrado == null) {
            throw new NotFoundException("O usuário " + usuario + " não existe no realm lab.");
        }
        return encontrado;
    }

    /** Usuário pelo id (GET users/{id}). */
    public JsonNode usuarioPorId(String id) {
        return keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/" + id)).getCorpo();
    }

    /** Grupo de primeiro nível pelo nome, ou null. */
    public JsonNode grupoOuNulo(String nome) {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/groups")
                .consulta("search", nome).consulta("exact", "true")).getCorpo();
        for (JsonNode grupo : lista.values()) {
            if (nome.equals(grupo.path("name").asString())) {
                return grupo;
            }
        }
        return null;
    }

    /** Papel de realm pelo nome, ou null. */
    public JsonNode papelRealmOuNulo(String nome) {
        RespostaKeycloak resposta = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/roles/" + nome).aceitar(404));
        return resposta.sucesso() ? resposta.getCorpo() : null;
    }

    public JsonNode papelRealm(String nome) {
        JsonNode papel = papelRealmOuNulo(nome);
        if (papel == null) {
            throw new NotFoundException("O papel " + nome + " não existe no realm lab.");
        }
        return papel;
    }

    /** Client scope pelo nome, ou null. */
    public JsonNode clientScopeOuNulo(String nome) {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/client-scopes")).getCorpo();
        for (JsonNode scope : lista.values()) {
            if (nome.equals(scope.path("name").asString())) {
                return scope;
            }
        }
        return null;
    }

    public JsonNode clientScope(String nome) {
        JsonNode scope = clientScopeOuNulo(nome);
        if (scope == null) {
            throw new NotFoundException("O client scope " + nome + " não existe no realm lab. Use Preparar na tela Início.");
        }
        return scope;
    }

    /** O realm lab existe? (GET /admin/realms/lab, 404 aceito) */
    public JsonNode realmOuNulo() {
        RespostaKeycloak resposta = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM).aceitar(404));
        return resposta.sucesso() ? resposta.getCorpo() : null;
    }
}
