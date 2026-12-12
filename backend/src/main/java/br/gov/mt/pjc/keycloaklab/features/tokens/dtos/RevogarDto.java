package br.gov.mt.pjc.keycloaklab.features.tokens.dtos;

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
public class RevogarDto {
    @NotBlank(message = "Cole o token")
    @Size(max = 16000)
    @Pattern(regexp = Padroes.JWT, message = Padroes.MENSAGEM_JWT)
    private String token;
    @NotBlank(message = "Informe o tipo")
    @Pattern(regexp = "^(access_token|refresh_token)$", message = "tipo deve ser access_token ou refresh_token")
    private String tipo;
    @NotBlank(message = "Escolha o client")
    @Pattern(regexp = Padroes.CLIENT_TOKENS, message = Padroes.MENSAGEM_CLIENT_TOKENS)
    private String client;
}
