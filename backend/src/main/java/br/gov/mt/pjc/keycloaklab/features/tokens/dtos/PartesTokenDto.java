package br.gov.mt.pjc.keycloaklab.features.tokens.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PartesTokenDto {
    private String cabecalho;
    private String payload;
    private String assinatura;
}
