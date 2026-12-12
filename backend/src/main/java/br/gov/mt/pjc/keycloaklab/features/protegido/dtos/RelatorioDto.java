package br.gov.mt.pjc.keycloaklab.features.protegido.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RelatorioDto {
    private String quem;
    private double vendasMes;
    private double ticketMedio;
    private int pedidos;
}
