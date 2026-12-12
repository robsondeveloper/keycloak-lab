package br.gov.mt.pjc.keycloaklab.features.tokens.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChaveDto {
    private String kid;
    private String kty;
    private String alg;
    private String use;
    private String modulo;
}
