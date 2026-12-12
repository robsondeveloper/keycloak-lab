package br.gov.mt.pjc.keycloaklab.features.protegido.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PedidoDto {
    private long id;
    private String cliente;
    private String produto;
    private int quantidade;
    private double total;
    private String situacao;
    private String criadoPor;
}
