package br.gov.mt.pjc.keycloaklab.features.protegido.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PedidosDto {
    private String quem;
    private List<PedidoDto> pedidos;
}
