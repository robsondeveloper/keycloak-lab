package br.gov.mt.pjc.keycloaklab.features.federacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Quem do LDAP já tem cópia no banco do Keycloak (consultado com users/count, que não importa ninguém). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuariosFederadosDto {
    private List<UsuarioImportadoDto> noKeycloak;
    private List<String> soNoLdap;
}
