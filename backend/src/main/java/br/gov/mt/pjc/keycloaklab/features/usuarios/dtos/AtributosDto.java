package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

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
public class AtributosDto {
    @Size(max = 60)
    @Pattern(regexp = "^[\\p{L}0-9 ._-]*$", message = "Departamento: letras, números, espaço, ponto, _ ou -")
    private String departamento;
}
