package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.keycloaklab.shared.http.RespostaHttp;
import tools.jackson.databind.JsonNode;

/**
 * Resposta do Keycloak. Erros de protocolo vêm como {@code {"error", "error_description"}} (padrão
 * OAuth 2.0); erros da Admin API como {@code {"errorMessage"}} ou {@code {"error"}}.
 */
public class RespostaKeycloak {

    private final RespostaHttp http;

    public RespostaKeycloak(RespostaHttp http) {
        this.http = http;
    }

    public int getStatus() {
        return http.getStatus();
    }

    public JsonNode getCorpo() {
        return http.getJson();
    }

    public String getTexto() {
        return http.getTexto();
    }

    public double getDuracaoMs() {
        return http.getDuracaoMs();
    }

    public boolean sucesso() {
        return http.sucesso();
    }

    public String cabecalho(String nome) {
        return http.cabecalho(nome);
    }

    /** Código OAuth do erro ("invalid_grant", "authorization_pending"...), ou null. */
    public String erroOauth() {
        JsonNode erro = getCorpo().path("error");
        return erro.isString() ? erro.asString() : null;
    }

    public String mensagemErro() {
        return HttpInstrumentado.mensagemErro(http);
    }

    /** Id do recurso criado: último segmento do cabeçalho Location (POST na Admin API devolve 201 + Location). */
    public String idCriado() {
        String local = cabecalho("location");
        return local == null ? null : local.substring(local.lastIndexOf('/') + 1);
    }
}
