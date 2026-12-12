package br.gov.mt.pjc.keycloaklab.features.servicos.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LigarDto {
    @NotNull(message = "Informe ligada: true ou false")
    private Boolean ligada;
}
