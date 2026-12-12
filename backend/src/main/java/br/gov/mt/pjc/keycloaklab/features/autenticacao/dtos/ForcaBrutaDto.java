package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ForcaBrutaDto {
    private String usuario;
    private boolean bloqueado;
    private int falhas;
    private Instant ultimaFalha;
    private String ultimoIp;
}
