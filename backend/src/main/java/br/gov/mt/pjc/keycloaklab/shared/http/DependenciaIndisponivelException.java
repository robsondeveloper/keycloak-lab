package br.gov.mt.pjc.keycloaklab.shared.http;

import lombok.Getter;

/** Não houve resposta: serviço parado, endereço errado ou timeout. */
@Getter
public class DependenciaIndisponivelException extends RuntimeException {

    private final String servico;
    private final String url;
    private final boolean timeout;

    public DependenciaIndisponivelException(String servico, String url, boolean timeout, Throwable causa) {
        super((timeout ? "O " + servico + " não respondeu a tempo em " : "Não foi possível comunicar com o " + servico + " em ")
                + url + ". " + dica(servico), causa);
        this.servico = servico;
        this.url = url;
        this.timeout = timeout;
    }

    private static String dica(String servico) {
        return switch (servico) {
            case "Keycloak" -> "Ele está em execução? A primeira subida leva cerca de 1 minuto "
                    + "(docker compose ps; docker compose logs keycloak).";
            case "backend" -> "A API protegida é o próprio backend: confira a porta configurada.";
            default -> "Ele está em execução? (docker compose ps)";
        };
    }
}
