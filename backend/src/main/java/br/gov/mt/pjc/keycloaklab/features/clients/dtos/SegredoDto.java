package br.gov.mt.pjc.keycloaklab.features.clients.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SegredoDto {
    private String clientId;
    private String segredo;
    private boolean igualAoDoLab;
}
