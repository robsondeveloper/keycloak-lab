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
public class ProvedorLdapDto {
    private String id;
    private String nome;
    private String fornecedor;
    private String url;
    private String usersDn;
    private String bindDn;
    private String filtroUsuarios;
    private String modoEdicao;
    private boolean importar;
    private List<MapperLdapDto> mappers;
}
