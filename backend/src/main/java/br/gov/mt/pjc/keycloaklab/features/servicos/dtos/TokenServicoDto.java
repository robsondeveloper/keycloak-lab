package br.gov.mt.pjc.keycloaklab.features.servicos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokenServicoDto {
    private String accessToken;
    private Long expiraEmSegundos;
    private List<String> audiencia;
    private String emitidoPara;
    private List<String> papeisRealm;
    private List<String> papeisApi;
    private JsonNode claims;
}
