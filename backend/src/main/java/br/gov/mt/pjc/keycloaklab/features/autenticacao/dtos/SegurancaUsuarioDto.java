package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SegurancaUsuarioDto {
    private String usuario;
    private String id;
    private List<String> acoesRequeridas;
    private List<CredencialDto> credenciais;
}
