package br.gov.mt.pjc.keycloaklab.features.protegido.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NovoPedidoDto {
    @NotBlank(message = "Informe o produto")
    @Size(max = 80)
    private String produto;
    @NotNull(message = "Informe a quantidade")
    @Min(1)
    @Max(99)
    private Integer quantidade;
}
