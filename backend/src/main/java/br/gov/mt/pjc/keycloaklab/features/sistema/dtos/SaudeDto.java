package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Estado resumido do Keycloak para o badge do frontend. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SaudeDto {
    private String estado;
    private String versao;
    private double latenciaMs;
    private String detalhe;
}
