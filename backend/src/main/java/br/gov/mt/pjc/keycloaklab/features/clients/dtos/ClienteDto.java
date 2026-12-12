package br.gov.mt.pjc.keycloaklab.features.clients.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Um client do realm lab, com os campos que os roteiros discutem. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClienteDto {
    private String id;
    private String clientId;
    private String nome;
    private String descricao;
    private boolean publico;
    private boolean fluxoPadrao;
    private boolean fluxoDireto;
    private boolean contasServico;
    private boolean dispositivo;
    private boolean tokenExchange;
    private String pkce;
    private List<String> redirectUris;
    private List<String> webOrigins;
    private List<String> postLogoutRedirectUris;
    private String backchannelLogoutUrl;
    private List<String> escoposPadrao;
    private List<String> escoposOpcionais;
}
