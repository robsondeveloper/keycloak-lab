package br.gov.mt.pjc.keycloaklab.features.federacao.dtos;

import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SenhaDto {
    @NotBlank(message = "Informe o usuário")
    @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO)
    private String usuario;
    @NotBlank(message = "Informe a nova senha")
    @Size(max = 100)
    private String novaSenha;
}
