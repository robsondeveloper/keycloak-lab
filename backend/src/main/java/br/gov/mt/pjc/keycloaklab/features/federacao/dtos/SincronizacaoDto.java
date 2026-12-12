package br.gov.mt.pjc.keycloaklab.features.federacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SincronizacaoDto {
    private String tipo;
    private int adicionados;
    private int atualizados;
    private int removidos;
    private int falhas;
    private String status;
}
