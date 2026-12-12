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
public class EnvioEmailDto {
    private String usuario;
    private String email;
    private List<String> acoes;
    private EmailResumoDto mensagem;
    private String link;
}
