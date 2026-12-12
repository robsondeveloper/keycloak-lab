package br.gov.mt.pjc.keycloaklab.features.usuarios.services;

import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.GrupoDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.MapperDepartamentoDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.NovoUsuarioDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.PapelDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.TokenExemploDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.UsuarioDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class UsuariosService {

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    RegistroChamadas registro;

    /**
     * Lista os usuários do realm. Atenção: com federação LDAP, listar sem filtro também consulta o
     * diretório e importa quem ainda não estava no banco (importação sob demanda do Keycloak).
     */
    public ResultadoDto<List<UsuarioDto>> listar() {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users")
                .consulta("briefRepresentation", "false").consulta("max", "100")).getCorpo();
        List<UsuarioDto> usuarios = new ArrayList<>();
        for (JsonNode usuario : lista.values()) {
            usuarios.add(paraDto(usuario, grupos(usuario.path("id").asString()), papeis(usuario.path("id").asString())));
        }
        return registro.resultado(usuarios);
    }

    public ResultadoDto<UsuarioDto> criar(NovoUsuarioDto novo) {
        if (admin.usuarioOuNulo(novo.getUsuario()) != null) {
            throw new BadRequestException("O usuário " + novo.getUsuario() + " já existe.");
        }
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("username", novo.getUsuario());
        corpo.put("email", novo.getEmail());
        corpo.put("firstName", Character.toUpperCase(novo.getUsuario().charAt(0)) + novo.getUsuario().substring(1));
        corpo.put("lastName", "Lab");
        corpo.put("enabled", true);
        corpo.put("emailVerified", true);
        corpo.put("credentials", List.of(Map.of("type", "password", "value", novo.getSenha(), "temporary", false)));
        if (novo.getGrupo() != null && !novo.getGrupo().isBlank()) {
            corpo.put("groups", List.of(novo.getGrupo()));
        }
        String id = keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/users").corpo(corpo)).idCriado();
        return registro.resultado(detalhe(id));
    }

    public ResultadoDto<RemocaoDto> remover(String id) {
        JsonNode usuario = admin.usuarioPorId(id);
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/users/" + id));
        return registro.resultado(new RemocaoDto(usuario.path("username").asString(), true));
    }

    public ResultadoDto<List<GrupoDto>> grupos() {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/groups")).getCorpo();
        List<GrupoDto> grupos = new ArrayList<>();
        for (JsonNode grupo : lista.values()) {
            String id = grupo.path("id").asString();
            List<String> papeis = nomes(keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/groups/" + id + "/role-mappings/realm")).getCorpo());
            grupos.add(new GrupoDto(id, grupo.path("name").asString(), grupo.path("path").asString(), papeis));
        }
        return registro.resultado(grupos);
    }

    public ResultadoDto<List<PapelDto>> papeis() {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/roles").consulta("briefRepresentation", "false")).getCorpo();
        List<PapelDto> papeis = new ArrayList<>();
        for (JsonNode papel : lista.values()) {
            String nome = papel.path("name").asString();
            boolean composto = papel.path("composite").asBoolean();
            List<String> compostos = composto
                    ? nomes(keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/roles/" + nome + "/composites")).getCorpo())
                    : List.of();
            papeis.add(new PapelDto(nome, papel.path("description").asString(null), composto, compostos));
        }
        papeis.sort((a, b) -> a.getNome().compareTo(b.getNome()));
        return registro.resultado(papeis);
    }

    public ResultadoDto<UsuarioDto> entrarNoGrupo(String id, String grupoId) {
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/users/" + id + "/groups/" + grupoId));
        return registro.resultado(detalhe(id));
    }

    public ResultadoDto<UsuarioDto> sairDoGrupo(String id, String grupoId) {
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/users/" + id + "/groups/" + grupoId));
        return registro.resultado(detalhe(id));
    }

    public ResultadoDto<UsuarioDto> adicionarPapel(String id, String papel) {
        JsonNode representacao = admin.papelRealm(papel);
        keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/users/" + id + "/role-mappings/realm").corpo(List.of(representacao)));
        return registro.resultado(detalhe(id));
    }

    public ResultadoDto<UsuarioDto> removerPapel(String id, String papel) {
        JsonNode representacao = admin.papelRealm(papel);
        keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/users/" + id + "/role-mappings/realm").corpo(List.of(representacao)));
        return registro.resultado(detalhe(id));
    }

    /** Grava (ou apaga, se vazio) o atributo departamento, declarado no user profile pelo preparar. */
    public ResultadoDto<UsuarioDto> atributos(String id, String departamento) {
        ObjectNode usuario = (ObjectNode) admin.usuarioPorId(id).deepCopy();
        ObjectNode atributos = usuario.withObject("attributes");
        if (departamento == null || departamento.isBlank()) {
            atributos.remove(Lab.ATRIBUTO_DEPARTAMENTO);
        } else {
            atributos.putArray(Lab.ATRIBUTO_DEPARTAMENTO).add(departamento.trim());
        }
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/users/" + id).corpo(usuario));
        return registro.resultado(detalhe(id));
    }

    /** generate-example-access-token: o token que sairia agora, sem login (como o "Evaluate" do console). */
    public ResultadoDto<TokenExemploDto> tokenExemplo(String id, String clientId) {
        JsonNode usuario = admin.usuarioPorId(id);
        String idCliente = admin.idCliente(clientId);
        JsonNode claims = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/clients/" + idCliente
                        + "/evaluate-scopes/generate-example-access-token")
                .consulta("userId", id).consulta("scope", "openid")).getCorpo();
        return registro.resultado(new TokenExemploDto(usuario.path("username").asString(), clientId, JwtUtils.papeisRealm(claims),
                JwtUtils.papeisCliente(claims, Lab.CLIENT_API), JwtUtils.audiencia(claims),
                claims.path(Lab.ATRIBUTO_DEPARTAMENTO).asString(null), claims));
    }

    public ResultadoDto<MapperDepartamentoDto> mapperDepartamento() {
        return registro.resultado(new MapperDepartamentoDto(mapper() != null, Lab.SCOPE_AUDIENCIA, Lab.ATRIBUTO_DEPARTAMENTO));
    }

    /** Liga/desliga o mapper que copia o atributo departamento para um claim do token. */
    public ResultadoDto<MapperDepartamentoDto> mapperDepartamento(boolean ligado) {
        JsonNode mapper = mapper();
        if (ligado && mapper == null) {
            keycloak.exigir(RequisicaoKeycloak.post(mappers()).corpo(Map.of(
                    "name", Lab.MAPPER_DEPARTAMENTO,
                    "protocol", "openid-connect",
                    "protocolMapper", "oidc-usermodel-attribute-mapper",
                    "config", Map.of(
                            "user.attribute", Lab.ATRIBUTO_DEPARTAMENTO,
                            "claim.name", Lab.ATRIBUTO_DEPARTAMENTO,
                            "jsonType.label", "String",
                            "access.token.claim", "true",
                            "id.token.claim", "true",
                            "userinfo.token.claim", "true",
                            "introspection.token.claim", "true"))));
        } else if (!ligado && mapper != null) {
            keycloak.exigir(RequisicaoKeycloak.delete(mappers() + "/" + mapper.path("id").asString()));
        }
        return registro.resultado(new MapperDepartamentoDto(ligado, Lab.SCOPE_AUDIENCIA, Lab.ATRIBUTO_DEPARTAMENTO));
    }

    private String mappers() {
        return Lab.ADMIN_REALM + "/client-scopes/" + admin.clientScope(Lab.SCOPE_AUDIENCIA).path("id").asString() + "/protocol-mappers/models";
    }

    private JsonNode mapper() {
        for (JsonNode mapper : keycloak.exigir(RequisicaoKeycloak.get(mappers())).getCorpo().values()) {
            if (Lab.MAPPER_DEPARTAMENTO.equals(mapper.path("name").asString())) {
                return mapper;
            }
        }
        return null;
    }

    public UsuarioDto detalhe(String id) {
        JsonNode usuario = admin.usuarioPorId(id);
        if (usuario == null || usuario.isMissingNode()) {
            throw new NotFoundException("Usuário não encontrado: " + id);
        }
        return paraDto(usuario, grupos(id), papeis(id));
    }

    private List<String> grupos(String id) {
        List<String> caminhos = new ArrayList<>();
        keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/" + id + "/groups")).getCorpo().values()
                .forEach(grupo -> caminhos.add(grupo.path("path").asString()));
        return caminhos;
    }

    /** Papéis de realm atribuídos diretamente (os herdados de grupo aparecem no token de exemplo). */
    private List<String> papeis(String id) {
        return nomes(keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/" + id + "/role-mappings/realm")).getCorpo());
    }

    private static List<String> nomes(JsonNode lista) {
        List<String> nomes = new ArrayList<>();
        lista.values().forEach(item -> nomes.add(item.path("name").asString()));
        nomes.sort(String::compareTo);
        return nomes;
    }

    public static UsuarioDto paraDto(JsonNode u, List<String> grupos, List<String> papeis) {
        Map<String, List<String>> atributos = new LinkedHashMap<>();
        u.path("attributes").properties().forEach(campo -> atributos.put(campo.getKey(), JsonUtils.textos(u.path("attributes"), campo.getKey())));
        String nome = (u.path("firstName").asString("") + " " + u.path("lastName").asString("")).trim();
        String federacao = u.path("federationLink").asString(null);
        return new UsuarioDto(u.path("id").asString(), u.path("username").asString(), u.path("email").asString(null),
                u.path("emailVerified").asBoolean(), u.path("enabled").asBoolean(), nome.isEmpty() ? null : nome,
                federacao != null ? "LDAP" : "LOCAL", federacao, grupos, papeis, atributos, JsonUtils.textos(u, "requiredActions"));
    }
}
