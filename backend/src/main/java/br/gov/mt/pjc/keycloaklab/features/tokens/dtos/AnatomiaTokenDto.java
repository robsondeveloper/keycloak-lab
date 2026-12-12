package br.gov.mt.pjc.keycloaklab.features.tokens.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnatomiaTokenDto {
    private JsonNode cabecalho;
    private JsonNode payload;
    private PartesTokenDto partes;
    private String algoritmo;
    private String kid;
    private String tipo;
    private boolean assinaturaValida;
    private String motivo;
    private ChaveDto chave;
    private Instant emitidoEm;
    private Instant expiraEm;
    private Long segundosRestantes;
}
