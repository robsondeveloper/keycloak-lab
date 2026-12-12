package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.util.List;

/** O token que SERIA emitido agora para o usuário nesse client (Evaluate do console admin). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokenExemploDto {
    private String usuario;
    private String client;
    private List<String> papeisRealm;
    private List<String> papeisApi;
    private List<String> audiencia;
    private String departamento;
    private JsonNode claims;
}
