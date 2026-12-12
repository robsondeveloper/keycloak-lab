package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FluxoStepUpDto {
    private String alias;
    private List<String> usadoPor;
    private Map<String, Integer> mapaAcr;
    private List<ExecucaoDto> execucoes;
}
