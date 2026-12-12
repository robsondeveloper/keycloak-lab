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
public class LogoutDto {
    @NotBlank(message = "Cole o ID token")
    @Size(max = 16000)
    @Pattern(regexp = Padroes.JWT, message = Padroes.MENSAGEM_JWT)
    private String idToken;
}
