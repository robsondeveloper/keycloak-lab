package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LigadoDto {
    @NotNull(message = "Informe ligado: true ou false")
    private Boolean ligado;
}
