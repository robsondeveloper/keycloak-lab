package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExecucaoDto {
    private int nivel;
    private String nome;
    private String provedor;
    private String requisito;
}
