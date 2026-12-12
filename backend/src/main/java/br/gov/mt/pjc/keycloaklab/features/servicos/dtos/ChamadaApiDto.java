package br.gov.mt.pjc.keycloaklab.features.servicos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

/** Resposta da API protegida, repassada (401/403 não viram erro do lab). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChamadaApiDto {
    private String metodo;
    private String recurso;
    private int status;
    private JsonNode corpo;
    private String wwwAuthenticate;
}
