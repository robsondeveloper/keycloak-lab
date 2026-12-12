package br.gov.mt.pjc.keycloaklab.features.fluxos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InicioFluxoDto {
    private String state;
    private String client;
    private String urlAutorizacao;
    private String redirectUri;
    private String codeVerifier;
    private String codeChallenge;
    private String metodoDesafio;
    private String nonce;
}
