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
public class TokensRenovadosDto {
    private br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto tokens;
    private JsonNode claimsAccess;
    private JsonNode claimsAnteriores;
}
