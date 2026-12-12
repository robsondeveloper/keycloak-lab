package br.gov.mt.pjc.keycloaklab.features.sistema.enums;

import lombok.Getter;

@Getter
public enum EstadoServidorEnum {
    ATIVO("Keycloak no ar e realm lab criado"),
    DEGRADADO("Keycloak no ar, mas o realm lab não existe (ou uma dependência caiu)"),
    INDISPONIVEL("Não respondeu");

    private final String descricao;

    EstadoServidorEnum(String descricao) {
        this.descricao = descricao;
    }
}
