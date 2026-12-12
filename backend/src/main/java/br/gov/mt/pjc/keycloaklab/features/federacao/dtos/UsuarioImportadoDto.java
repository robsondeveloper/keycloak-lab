package br.gov.mt.pjc.keycloaklab.features.federacao.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioImportadoDto {
    private String usuario;
    private String id;
    private String federacao;
    private Instant criadoEm;
}
