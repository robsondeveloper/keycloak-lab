package br.gov.mt.pjc.keycloaklab.shared.constants;

/** Expressões regulares usadas na validação das entradas. */
public final class Padroes {

    private Padroes() {
    }

    /** clientId de um client do lab: "lab-bff". */
    public static final String CLIENT_LAB = "^lab-(spa|bff|servico|dispositivo|api)$";
    public static final String MENSAGEM_CLIENT_LAB = "Use um client do lab: lab-spa, lab-bff, lab-servico, lab-dispositivo ou lab-api";
    /** Clients onde pessoas fazem login com código: "lab-spa" ou "lab-bff". */
    public static final String CLIENT_CODIGO = "^lab-(spa|bff)$";
    public static final String MENSAGEM_CLIENT_CODIGO = "Use lab-spa (público) ou lab-bff (confidencial)";

    /** Clients que recebem refresh token de uma pessoa (código ou dispositivo): podem renovar e revogar. */
    public static final String CLIENT_TOKENS = "^lab-(spa|bff|dispositivo)$";
    public static final String MENSAGEM_CLIENT_TOKENS = "Use o client que recebeu o token: lab-spa, lab-bff ou lab-dispositivo";
    /** Nome de usuário do Keycloak/LDAP. */
    public static final String USUARIO = "^[a-z0-9][a-z0-9._-]{1,39}$";
    public static final String MENSAGEM_USUARIO = "Usuário inválido: use 2 a 40 minúsculas, números, ponto, _ ou -";
    /** UUID gerado pelo Keycloak. */
    public static final String UUID = "^[0-9a-fA-F-]{36}$";
    public static final String MENSAGEM_UUID = "Identificador inválido (UUID do Keycloak)";
    /** JWT compacto: três partes base64url separadas por ponto. */
    public static final String JWT = "^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*$";
    public static final String MENSAGEM_JWT = "Cole um JWT completo (três partes separadas por ponto)";
    /** Escopos OAuth separados por espaço. */
    public static final String ESCOPO = "^[A-Za-z0-9_:.-]+( [A-Za-z0-9_:.-]+)*$";
}
