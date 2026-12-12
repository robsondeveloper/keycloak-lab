package br.gov.mt.pjc.keycloaklab.features.fluxos.enums;

import lombok.Getter;

@Getter
public enum SituacaoFluxoEnum {
    AGUARDANDO("URL de autorização gerada; esperando o navegador voltar ao callback"),
    CONCLUIDO("Code trocado por tokens"),
    ERRO("O Keycloak devolveu erro no callback ou recusou a troca do code");

    private final String descricao;

    SituacaoFluxoEnum(String descricao) {
        this.descricao = descricao;
    }
}
