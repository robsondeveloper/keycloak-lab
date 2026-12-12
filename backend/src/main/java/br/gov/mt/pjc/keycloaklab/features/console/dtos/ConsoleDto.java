package br.gov.mt.pjc.keycloaklab.features.console.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsoleDto {
    private int status;
    private JsonNode resposta;
    private String erro;
}
