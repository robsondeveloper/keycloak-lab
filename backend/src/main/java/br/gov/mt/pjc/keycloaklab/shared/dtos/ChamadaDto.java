package br.gov.mt.pjc.keycloaklab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Uma chamada feita pelo backend durante a requisição: HTTP ao Keycloak, operação LDAP, GraphQL ao
 * LLDAP, consulta ao Mailpit, chamada à própria API protegida ou um redirecionamento do navegador.
 * É o que o terminal do frontend mostra.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChamadaDto {
    public static final String ALVO_KEYCLOAK = "KEYCLOAK";
    public static final String ALVO_LDAP = "LDAP";
    public static final String ALVO_LLDAP = "LLDAP";
    public static final String ALVO_MAILPIT = "MAILPIT";
    public static final String ALVO_API = "API";
    public static final String ALVO_NAVEGADOR = "NAVEGADOR";

    private String alvo;
    /** Equivalente na CLI (kcadm.sh, curl, ldapsearch) ou a URL que o navegador abriu. */
    private String cli;
    /** Verbo HTTP, operação LDAP (BIND, SEARCH, EXOP) ou EVENTO. */
    private String metodo;
    /** Caminho + query no servidor, ou DN base + filtro no LDAP. */
    private String caminho;
    /** Status HTTP, código de resultado LDAP ou null. */
    private Integer status;
    private double duracaoMs;
    private String identidade;
    private List<String> cabecalhos;
    /** Enviado (mascarado e truncado). */
    private String corpo;
    /** Recebido (mascarado e truncado). */
    private String resposta;
    private String erro;
}
