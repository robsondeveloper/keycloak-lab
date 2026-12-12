package br.gov.mt.pjc.keycloaklab.features.fluxos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoFluxoDto {
    private String state;
    private String client;
    private String situacao;
    private int tentativas;
    private String erro;
    private String usuario;
    private br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto tokens;
    private JsonNode claimsAccess;
    private JsonNode claimsId;
}
