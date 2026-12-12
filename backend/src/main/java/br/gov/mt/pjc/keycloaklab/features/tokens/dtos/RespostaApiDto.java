package br.gov.mt.pjc.keycloaklab.features.tokens.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

/** Resposta repassada de um endpoint (o status não vira erro do lab). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RespostaApiDto {
    private int status;
    private JsonNode corpo;
}
