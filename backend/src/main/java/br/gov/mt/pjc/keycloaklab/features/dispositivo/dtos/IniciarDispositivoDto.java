package br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos;

import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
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
public class IniciarDispositivoDto {
    @Size(max = 200)
    @Pattern(regexp = Padroes.ESCOPO, message = "Escopos separados por espaço (ex.: openid profile)")
    private String escopo;
}
