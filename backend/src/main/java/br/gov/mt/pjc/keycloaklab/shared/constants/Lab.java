package br.gov.mt.pjc.keycloaklab.shared.constants;

import java.util.List;

/**
 * Nomes de tudo o que o laboratório cria no Keycloak e no LLDAP. Centralizados aqui para que a
 * preparação, os services e os testes usem exatamente os mesmos identificadores.
 */
public final class Lab {

    private Lab() {
    }

    public static final String REALM = "lab";
    public static final String REALM_NOME = "Loja Lab";
    public static final String REALM_MASTER = "master";
    public static final String CONTAINER_KEYCLOAK = "keycloak-lab-keycloak";
    public static final String KCADM = "docker exec " + CONTAINER_KEYCLOAK + " /opt/keycloak/bin/kcadm.sh";

    // Endpoints de protocolo OIDC do realm (relativos à URL do Keycloak)
    public static final String OIDC = "/realms/" + REALM + "/protocol/openid-connect";
    public static final String TOKEN = OIDC + "/token";
    public static final String AUTH = OIDC + "/auth";
    public static final String CERTS = OIDC + "/certs";
    public static final String USERINFO = OIDC + "/userinfo";
    public static final String INTROSPECT = OIDC + "/token/introspect";
    public static final String REVOKE = OIDC + "/revoke";
    public static final String LOGOUT = OIDC + "/logout";
    public static final String DEVICE = OIDC + "/auth/device";
    public static final String DISCOVERY = "/realms/" + REALM + "/.well-known/openid-configuration";
    public static final String ADMIN_REALM = "/admin/realms/" + REALM;

    // Clients
    public static final String CLIENT_SPA = "lab-spa";
    public static final String CLIENT_BFF = "lab-bff";
    public static final String CLIENT_SERVICO = "lab-servico";
    public static final String CLIENT_DISPOSITIVO = "lab-dispositivo";
    public static final String CLIENT_API = "lab-api";
    public static final List<String> CLIENTS = List.of(CLIENT_SPA, CLIENT_BFF, CLIENT_SERVICO, CLIENT_DISPOSITIVO, CLIENT_API);
    /** Clients em que uma pessoa faz login (aparecem nas sessões). */
    public static final List<String> CLIENTS_INTERATIVOS = List.of(CLIENT_SPA, CLIENT_BFF, CLIENT_DISPOSITIVO);

    // Client scope de audiência
    public static final String SCOPE_AUDIENCIA = "lab-api-audience";
    public static final String MAPPER_AUDIENCIA = "lab-api-audience-mapper";
    public static final String MAPPER_DEPARTAMENTO = "lab-departamento";
    public static final String ATRIBUTO_DEPARTAMENTO = "departamento";

    // Papéis de realm e client roles da API
    public static final String PAPEL_CLIENTE = "cliente";
    public static final String PAPEL_VENDEDOR = "vendedor";
    public static final String PAPEL_GERENTE = "gerente";
    public static final List<String> PAPEIS_REALM = List.of(PAPEL_CLIENTE, PAPEL_VENDEDOR, PAPEL_GERENTE);
    public static final String PAPEL_PEDIDOS_LER = "pedidos:ler";
    public static final String PAPEL_PEDIDOS_ESCREVER = "pedidos:escrever";
    public static final String PAPEL_RELATORIOS_VER = "relatorios:ver";
    public static final List<String> PAPEIS_API = List.of(PAPEL_PEDIDOS_LER, PAPEL_PEDIDOS_ESCREVER, PAPEL_RELATORIOS_VER);

    // Grupos
    public static final String GRUPO_CLIENTES = "clientes";
    public static final String GRUPO_VENDAS = "vendas";
    public static final String GRUPO_GERENCIA = "gerencia";

    // Usuários locais (senhas de estudo, respeitam a política length(10) and digits(1) and notUsername)
    public static final List<UsuarioLab> USUARIOS = List.of(
            new UsuarioLab("ana", "Ana", "Gerente", "senha-ana-123", GRUPO_GERENCIA),
            new UsuarioLab("bruno", "Bruno", "Vendedor", "senha-bruno-123", GRUPO_VENDAS),
            new UsuarioLab("carla", "Carla", "Cliente", "senha-carla-123", GRUPO_CLIENTES));

    // Usuários e grupo que vivem no LLDAP
    public static final List<UsuarioLab> USUARIOS_LDAP = List.of(
            new UsuarioLab("diego", "Diego", "Diretório", "senha-diego-123", null),
            new UsuarioLab("elisa", "Elisa", "Diretório", "senha-elisa-123", null));
    public static final String GRUPO_LDAP = "lab-ldap-vendas";

    // Federação LDAP
    public static final String FEDERACAO = "lab-lldap";
    public static final String MAPPER_GRUPOS_LDAP = "grupos-ldap";

    // Fluxo de step-up (acr_values=mfa exige OTP)
    public static final String FLUXO_STEP_UP = "lab-navegador-step-up";
    public static final String ACR_SENHA = "senha";
    public static final String ACR_MFA = "mfa";

    // E-mail
    public static final String REMETENTE = "nao-responda@lab.local";
    public static final String DOMINIO_EMAIL = "lab.local";

    // Política de senha e força bruta
    public static final String POLITICA_SENHA = "length(10) and digits(1) and notUsername";
    public static final int FALHAS_FORCA_BRUTA = 5;

    // Prefixo dos objetos criados pelos testes
    public static final String PREFIXO_TESTE = "teste-";

    /** Uma persona dos roteiros. */
    public record UsuarioLab(String usuario, String nome, String sobrenome, String senha, String grupo) {
        public String email() {
            return usuario + "@" + DOMINIO_EMAIL;
        }
    }
}
