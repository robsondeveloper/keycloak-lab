package br.gov.mt.pjc.keycloaklab.features.servicos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AudienciaDto {
    private boolean ligada;
    private String scope;
    private String mapper;
}
