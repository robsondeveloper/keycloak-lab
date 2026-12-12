package br.gov.mt.pjc.keycloaklab.features.federacao.services;

import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.EntradaLdapDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.MapperLdapDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.ProvedorLdapDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.SincronizacaoDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.UsuarioImportadoDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.UsuariosFederadosDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.UsuarioDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.services.UsuariosService;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.AdminLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.ldap.LdapClient;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import javax.naming.ldap.LdapContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class FederacaoService {

    private static final String TIPO_USER_STORAGE = "org.keycloak.storage.UserStorageProvider";
    private static final String TIPO_MAPPER_LDAP = "org.keycloak.storage.ldap.mappers.LDAPStorageMapper";
    private static final String[] ATRIBUTOS = {"uid", "cn", "givenName", "sn", "mail", "memberOf"};

    @Inject
    KeycloakClient keycloak;

    @Inject
    AdminLab admin;

    @Inject
    LdapClient ldap;

    @Inject
    UsuariosService usuarios;

    @Inject
    RegistroChamadas registro;

    public ResultadoDto<ProvedorLdapDto> provedor() {
        JsonNode provedor = componente();
        JsonNode config = provedor.path("config");
        List<MapperLdapDto> mappers = new ArrayList<>();
        keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/components")
                        .consulta("parent", provedor.path("id").asString()).consulta("type", TIPO_MAPPER_LDAP)).getCorpo().values()
                .forEach(mapper -> mappers.add(new MapperLdapDto(mapper.path("name").asString(), mapper.path("providerId").asString())));
        mappers.sort((a, b) -> a.getNome().compareTo(b.getNome()));
        return registro.resultado(new ProvedorLdapDto(provedor.path("id").asString(), provedor.path("name").asString(),
                primeiro(config, "vendor"), primeiro(config, "connectionUrl"), primeiro(config, "usersDn"), primeiro(config, "bindDn"),
                primeiro(config, "customUserSearchFilter"), primeiro(config, "editMode"), "true".equals(primeiro(config, "importEnabled")),
                mappers));
    }

    /** Lê o diretório direto, pelo protocolo LDAP (BIND + SEARCH), sem passar pelo Keycloak. */
    public ResultadoDto<List<EntradaLdapDto>> ldap(String uid) {
        LdapContext contexto = ldap.conectar();
        try {
            String filtro = uid == null || uid.isBlank() ? "(objectClass=person)" : "(&(objectClass=person)(uid=" + uid + "))";
            List<EntradaLdapDto> entradas = new ArrayList<>();
            for (LdapClient.Entrada entrada : ldap.buscar(contexto, ldap.usuariosDn(), filtro, ATRIBUTOS)) {
                String nome = entrada.primeiro("cn");
                if (nome == null) {
                    nome = ((entrada.primeiro("givenName") == null ? "" : entrada.primeiro("givenName")) + " "
                            + (entrada.primeiro("sn") == null ? "" : entrada.primeiro("sn"))).trim();
                }
                entradas.add(new EntradaLdapDto(entrada.dn(), entrada.primeiro("uid"), nome, entrada.primeiro("mail"), entrada.todos("memberOf")));
            }
            return registro.resultado(entradas);
        } finally {
            LdapClient.fechar(contexto);
        }
    }

    /**
     * Compara o diretório com o banco do Keycloak. Usa {@code GET users/count?username=}, que conta só o
     * banco local: buscar ou listar usuários consultaria o LDAP e importaria todo mundo.
     */
    public ResultadoDto<UsuariosFederadosDto> usuarios() {
        List<String> uids = new ArrayList<>();
        LdapContext contexto = ldap.conectar();
        try {
            ldap.buscar(contexto, ldap.usuariosDn(), "(&(objectClass=person)(!(uid=admin)))", "uid")
                    .forEach(entrada -> uids.add(entrada.primeiro("uid")));
        } finally {
            LdapClient.fechar(contexto);
        }
        List<UsuarioImportadoDto> noKeycloak = new ArrayList<>();
        List<String> soNoLdap = new ArrayList<>();
        for (String uid : uids) {
            int quantos = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/count").consulta("username", uid))
                    .getCorpo().asInt();
            if (quantos == 0) {
                soNoLdap.add(uid);
                continue;
            }
            JsonNode usuario = admin.usuarioOuNulo(uid);
            if (usuario != null) {
                noKeycloak.add(new UsuarioImportadoDto(uid, usuario.path("id").asString(), usuario.path("federationLink").asString(null),
                        JsonUtils.instante(usuario, "createdTimestamp")));
            }
        }
        return registro.resultado(new UsuariosFederadosDto(noKeycloak, soNoLdap));
    }

    public ResultadoDto<SincronizacaoDto> sincronizar(String tipo) {
        String acao = "COMPLETA".equals(tipo) ? "triggerFullSync" : "triggerChangedUsersSync";
        JsonNode resultado = keycloak.exigir(RequisicaoKeycloak.post(Lab.ADMIN_REALM + "/user-storage/"
                + componente().path("id").asString() + "/sync").consulta("action", acao)).getCorpo();
        return registro.resultado(new SincronizacaoDto(tipo, resultado.path("added").asInt(), resultado.path("updated").asInt(),
                resultado.path("removed").asInt(), resultado.path("failed").asInt(), resultado.path("status").asString(null)));
    }

    /** reset-password: funciona para usuário local; para usuário do LDAP em READ_ONLY o Keycloak recusa. */
    public ResultadoDto<UsuarioDto> senha(String usuario, String novaSenha) {
        String id = admin.usuario(usuario).path("id").asString();
        keycloak.exigir(RequisicaoKeycloak.put(Lab.ADMIN_REALM + "/users/" + id + "/reset-password")
                .corpo(Map.of("type", "password", "value", novaSenha, "temporary", false)));
        return registro.resultado(usuarios.detalhe(id));
    }

    /**
     * Apaga as cópias locais dos usuários do LDAP. Em READ_ONLY o Keycloak não mexe no diretório: só tira a
     * cópia do banco (e ela volta no próximo login, busca ou sincronização).
     */
    public ResultadoDto<List<RemocaoDto>> removerImportados() {
        UsuariosFederadosDto federados = usuarios().getDados();
        List<RemocaoDto> removidos = new ArrayList<>();
        for (UsuarioImportadoDto usuario : federados.getNoKeycloak()) {
            keycloak.exigir(RequisicaoKeycloak.delete(Lab.ADMIN_REALM + "/users/" + usuario.getId()));
            removidos.add(new RemocaoDto(usuario.getUsuario(), true));
        }
        return registro.resultado(removidos);
    }

    private JsonNode componente() {
        JsonNode lista = keycloak.exigir(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/components")
                .consulta("type", TIPO_USER_STORAGE).consulta("name", Lab.FEDERACAO)).getCorpo();
        if (!lista.isArray() || lista.isEmpty()) {
            throw new NotFoundException("A federação " + Lab.FEDERACAO + " não existe no realm lab. Use Preparar na tela Início.");
        }
        return lista.get(0);
    }

    private static String primeiro(JsonNode config, String chave) {
        return config.path(chave).path(0).asString(null);
    }
}
