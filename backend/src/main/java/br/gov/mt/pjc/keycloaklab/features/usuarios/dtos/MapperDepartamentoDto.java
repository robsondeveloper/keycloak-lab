package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MapperDepartamentoDto {
    private boolean ligado;
    private String scope;
    private String claim;
}
