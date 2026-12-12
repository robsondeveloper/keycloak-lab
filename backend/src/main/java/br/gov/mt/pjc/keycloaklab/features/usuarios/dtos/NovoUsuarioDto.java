package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import jakarta.validation.constraints.Email;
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
public class NovoUsuarioDto {
    @NotBlank(message = "Informe o usuário")
    @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO)
    private String usuario;
    @NotBlank(message = "Informe o e-mail")
    @Email(message = "E-mail inválido")
    @Size(max = 120)
    private String email;
    @NotBlank(message = "Informe a senha")
    @Size(max = 100)
    private String senha;
    @Pattern(regexp = "^/[A-Za-z0-9._-]{1,60}$", message = "Grupo no formato /nome (ex.: /clientes)")
    private String grupo;
}
