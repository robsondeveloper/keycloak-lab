package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AcaoRequeridaDto {
    private String alias;
    private String nome;
    private boolean habilitada;
    private boolean padrao;
    private int prioridade;
}
