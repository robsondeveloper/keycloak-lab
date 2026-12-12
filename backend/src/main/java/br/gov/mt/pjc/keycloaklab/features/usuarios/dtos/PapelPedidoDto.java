package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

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
public class PapelPedidoDto {
    @NotBlank(message = "Informe o papel")
    @Pattern(regexp = "^[A-Za-z0-9:._-]{1,60}$", message = "Papel inválido")
    private String papel;
}
