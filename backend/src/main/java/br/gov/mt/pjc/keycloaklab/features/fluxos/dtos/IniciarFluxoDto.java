package br.gov.mt.pjc.keycloaklab.features.fluxos.dtos;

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
public class IniciarFluxoDto {
    @NotBlank(message = "Escolha o client")
    @Pattern(regexp = Padroes.CLIENT_CODIGO, message = Padroes.MENSAGEM_CLIENT_CODIGO)
    private String client;
    @Size(max = 200)
    @Pattern(regexp = Padroes.ESCOPO, message = "Escopos separados por espaço (ex.: openid profile email)")
    private String escopo;
    @Pattern(regexp = "^(senha|mfa)$", message = "acr deve ser senha ou mfa")
    private String acr;
    @Pattern(regexp = "^(login|consent|none)$", message = "prompt deve ser login, consent ou none")
    private String prompt;
}
