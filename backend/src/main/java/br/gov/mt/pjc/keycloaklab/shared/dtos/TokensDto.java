package br.gov.mt.pjc.keycloaklab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

/** Resposta do token endpoint, com nomes em português. Os tokens vão inteiros (exceção didática). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokensDto {
    private String accessToken;
    private String idToken;
    private String refreshToken;
    private String tipo;
    private Long expiraEmSegundos;
    private Long refreshExpiraEmSegundos;
    private String escopo;

    public static TokensDto de(JsonNode resposta) {
        return new TokensDto(
                resposta.path("access_token").asString(null),
                resposta.path("id_token").asString(null),
                resposta.path("refresh_token").asString(null),
                resposta.path("token_type").asString(null),
                resposta.has("expires_in") ? resposta.path("expires_in").asLong() : null,
                resposta.has("refresh_expires_in") ? resposta.path("refresh_expires_in").asLong() : null,
                resposta.path("scope").asString(null));
    }
}
