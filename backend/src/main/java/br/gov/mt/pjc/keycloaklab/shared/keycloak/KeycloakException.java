package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import lombok.Getter;

/** O Keycloak respondeu com erro (4xx/5xx). O manipulador de exceções traduz para o frontend. */
@Getter
public class KeycloakException extends RuntimeException {

    private final int status;
    private final String caminho;
    /** Código OAuth ("invalid_grant") quando o erro veio de um endpoint de protocolo. */
    private final String erroOauth;

    public KeycloakException(int status, String mensagem, String caminho, String erroOauth) {
        super(mensagem);
        this.status = status;
        this.caminho = caminho;
        this.erroOauth = erroOauth;
    }
}
