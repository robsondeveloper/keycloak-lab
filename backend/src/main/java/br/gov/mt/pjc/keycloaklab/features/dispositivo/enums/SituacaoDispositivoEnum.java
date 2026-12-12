package br.gov.mt.pjc.keycloaklab.features.dispositivo.enums;

import lombok.Getter;

@Getter
public enum SituacaoDispositivoEnum {
    PENDENTE("authorization_pending: a pessoa ainda não aprovou"),
    DEVAGAR("slow_down: consultou cedo demais, o intervalo aumenta 5 s"),
    CONCLUIDO("Aprovado: tokens emitidos"),
    EXPIRADO("expired_token: o código venceu, comece de novo"),
    NEGADO("access_denied: a pessoa recusou");

    private final String descricao;

    SituacaoDispositivoEnum(String descricao) {
        this.descricao = descricao;
    }
}
