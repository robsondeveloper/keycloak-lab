package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AcaoRequeridaPedidoDto {
    @NotNull(message = "Informe habilitada")
    private Boolean habilitada;
    private Boolean padrao;
}
