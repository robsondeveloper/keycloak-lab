package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PassoPreparacaoDto {
    private String descricao;
    private String situacao;
}
