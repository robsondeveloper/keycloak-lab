package br.gov.mt.pjc.keycloaklab.features.federacao.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SincronizarDto {
    @NotBlank(message = "Informe o tipo")
    @Pattern(regexp = "^(COMPLETA|ALTERADOS)$", message = "tipo deve ser COMPLETA ou ALTERADOS")
    private String tipo;
}
