package br.gov.mt.pjc.keycloaklab.features.servicos.dtos;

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
public class TrocaDto {
    @NotBlank(message = "Cole o subject token (access token emitido para o lab-bff)")
    @Size(max = 16000)
    @Pattern(regexp = Padroes.JWT, message = Padroes.MENSAGEM_JWT)
    private String subjectToken;
    @Pattern(regexp = Padroes.CLIENT_LAB, message = Padroes.MENSAGEM_CLIENT_LAB)
    private String audiencia;
}
