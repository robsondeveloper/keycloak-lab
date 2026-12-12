package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Estado de uma dependência do lab (LDAP, Mailpit). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DependenciaDto {
    private String nome;
    private String estado;
    private String detalhe;
}
