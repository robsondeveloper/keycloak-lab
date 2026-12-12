package br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsultaDispositivoDto {
    private String situacao;
    private String erro;
    private String descricao;
    private int tentativas;
    private int intervaloSegundos;
    private String usuario;
    private br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto tokens;
    private JsonNode claimsAccess;
}
