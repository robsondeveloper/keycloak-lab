package br.gov.mt.pjc.keycloaklab.features.protegido.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

/** Quem está chamando, segundo o token validado pelo quarkus-oidc. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EuDto {
    private String usuario;
    private List<String> papeis;
    private List<String> audiencia;
    private String emitidoPara;
    private String issuer;
    private Instant expiraEm;
    private JsonNode claims;
}
