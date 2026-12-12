package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.util.List;

/** Campos principais do discovery document (/.well-known/openid-configuration). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DiscoveryDto {
    private String issuer;
    private String authorizationEndpoint;
    private String tokenEndpoint;
    private String jwksUri;
    private String userinfoEndpoint;
    private String introspectionEndpoint;
    private String revocationEndpoint;
    private String endSessionEndpoint;
    private String deviceAuthorizationEndpoint;
    private List<String> grantTypes;
    private List<String> codeChallengeMethods;
    private List<String> escopos;
    private JsonNode documento;
}
