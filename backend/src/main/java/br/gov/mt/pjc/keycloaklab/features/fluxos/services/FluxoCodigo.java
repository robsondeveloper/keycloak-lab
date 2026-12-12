package br.gov.mt.pjc.keycloaklab.features.fluxos.services;

import br.gov.mt.pjc.keycloaklab.features.fluxos.enums.SituacaoFluxoEnum;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Estado de um fluxo de código em andamento (fica 10 minutos na memória do backend). */
@Getter
@Setter
public class FluxoCodigo {
    private final String state;
    private final String client;
    private final String redirectUri;
    private final String codeVerifier;
    private final String nonce;
    private final String origem;
    private final Instant criadoEm = Instant.now();
    private SituacaoFluxoEnum situacao = SituacaoFluxoEnum.AGUARDANDO;
    private String code;
    private int tentativas;
    private String erro;
    private String usuario;
    private TokensDto tokens;
    private JsonNode claimsAccess;
    private JsonNode claimsId;
    private final List<ChamadaDto> linhaDoTempo = new ArrayList<>();

    public FluxoCodigo(String state, String client, String redirectUri, String codeVerifier, String nonce, String origem) {
        this.state = state;
        this.client = client;
        this.redirectUri = redirectUri;
        this.codeVerifier = codeVerifier;
        this.nonce = nonce;
        this.origem = origem;
    }

    public synchronized void registrar(List<ChamadaDto> chamadas) {
        linhaDoTempo.addAll(chamadas);
    }

    public synchronized List<ChamadaDto> linhaDoTempo() {
        return List.copyOf(linhaDoTempo);
    }
}
