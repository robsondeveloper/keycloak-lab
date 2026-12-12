package br.gov.mt.pjc.keycloaklab.features.federacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EntradaLdapDto {
    private String dn;
    private String uid;
    private String nome;
    private String email;
    private List<String> grupos;
}
