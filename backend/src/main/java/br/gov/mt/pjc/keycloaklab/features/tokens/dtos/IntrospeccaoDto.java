package br.gov.mt.pjc.keycloaklab.features.tokens.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IntrospeccaoDto {
    private boolean ativo;
    private JsonNode resposta;
}
