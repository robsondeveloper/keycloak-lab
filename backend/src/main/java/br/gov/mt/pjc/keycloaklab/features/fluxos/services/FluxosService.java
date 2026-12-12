package br.gov.mt.pjc.keycloaklab.features.fluxos.services;

import br.gov.mt.pjc.keycloaklab.features.fluxos.dtos.IniciarFluxoDto;
import br.gov.mt.pjc.keycloaklab.features.fluxos.dtos.InicioFluxoDto;
import br.gov.mt.pjc.keycloaklab.features.fluxos.dtos.ResultadoFluxoDto;
import br.gov.mt.pjc.keycloaklab.features.fluxos.enums.SituacaoFluxoEnum;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.OidcLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.MascaraUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.PkceUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Authorization Code + PKCE do jeito que um BFF faz: o backend gera verifier/state/nonce, o navegador vai
 * ao Keycloak, volta ao callback com o code e o backend troca o code por tokens no canal de trás.
 */
@ApplicationScoped
public class FluxosService {

    private static final String ESCOPO_PADRAO = "openid profile email";

    @Inject
    KeycloakClient keycloak;

    @Inject
    OidcLab oidc;

    @Inject
    RepositorioFluxos repositorio;

    @Inject
    RegistroChamadas registro;

    @ConfigProperty(name = "lab.frontend.url")
    String urlFrontend;

    public ResultadoDto<InicioFluxoDto> iniciar(IniciarFluxoDto pedido, String origemNavegador) {
        String origem = origemPermitida(origemNavegador);
        String redirectUri = origem + "/v1/fluxos/callback";
        String verifier = PkceUtils.gerarVerifier();
        String desafio = PkceUtils.desafioS256(verifier);
        String state = PkceUtils.aleatorio(24);
        String nonce = PkceUtils.aleatorio(16);
        String escopo = pedido.getEscopo() == null || pedido.getEscopo().isBlank() ? ESCOPO_PADRAO : pedido.getEscopo().trim();

        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("client_id", pedido.getClient());
        parametros.put("response_type", "code");
        parametros.put("redirect_uri", redirectUri);
        parametros.put("scope", escopo);
        parametros.put("state", state);
        parametros.put("nonce", nonce);
        parametros.put("code_challenge", desafio);
        parametros.put("code_challenge_method", "S256");
        if (pedido.getAcr() != null && !pedido.getAcr().isBlank()) {
            parametros.put("acr_values", pedido.getAcr());
        }
        if (pedido.getPrompt() != null && !pedido.getPrompt().isBlank()) {
            parametros.put("prompt", pedido.getPrompt());
        }
        String consulta = KeycloakClient.codificar(parametros);
        String url = keycloak.urlPublica() + Lab.AUTH + "?" + consulta;

        FluxoCodigo fluxo = new FluxoCodigo(state, pedido.getClient(), redirectUri, verifier, nonce, origem);
        ChamadaDto autorizar = keycloak.chamadaNavegador(url, Lab.AUTH + "?" + consulta, null,
                "O navegador abre esta URL: o Keycloak mostra a tela de login e depois redireciona para o redirect_uri com ?code&state");
        registro.registrar(autorizar);
        fluxo.registrar(List.of(autorizar));
        repositorio.guardar(fluxo);
        return registro.resultado(new InicioFluxoDto(state, pedido.getClient(), url, redirectUri, verifier, desafio, "S256", nonce));
    }

    /** Destino do navegador depois do login. Devolve a URL do frontend para onde redirecionar. */
    public String callback(String code, String state, String iss, String erro, String descricaoErro, boolean navegador) {
        FluxoCodigo fluxo = repositorio.buscar(state).orElse(null);
        if (fluxo == null) {
            if (navegador) {
                return urlFrontend + "/fluxo-codigo?erro=state-desconhecido";
            }
            throw new BadRequestException("state desconhecido ou expirado (o lab guarda cada fluxo por 10 minutos). "
                    + "Proteção contra CSRF: o callback só aceita o state que o próprio backend gerou.");
        }
        Map<String, String> recebidos = new LinkedHashMap<>();
        recebidos.put("code", code);
        recebidos.put("state", state);
        recebidos.put("iss", iss);
        recebidos.put("error", erro);
        recebidos.put("error_description", descricaoErro);
        recebidos.values().removeIf(valor -> valor == null);
        String consulta = KeycloakClient.codificar(recebidos);
        String destino = fluxo.getOrigem() + "/fluxo-codigo?state=" + state;
        registro.registrar(keycloak.chamadaNavegador(MascaraUtils.mascararUrl(fluxo.getOrigem() + "/v1/fluxos/callback?" + consulta),
                MascaraUtils.mascararUrl("/v1/fluxos/callback?" + consulta), 302,
                "O Keycloak redirecionou o navegador de volta com o code. O backend confere o state e troca o code."));

        String issuer = keycloak.urlPublica() + "/realms/" + Lab.REALM;
        if (erro != null) {
            fluxo.setErro("O Keycloak devolveu erro no callback: " + erro + (descricaoErro != null ? " — " + descricaoErro : ""));
            if (fluxo.getTokens() == null) {
                fluxo.setSituacao(SituacaoFluxoEnum.ERRO);
            }
        } else if (iss != null && !issuer.equals(iss)) {
            // RFC 9207: o parâmetro iss do callback evita a confusão entre servidores de autorização (mix-up)
            fluxo.setErro("iss do callback (" + iss + ") diferente do issuer esperado (" + issuer + ")");
            fluxo.setSituacao(SituacaoFluxoEnum.ERRO);
        } else if (code == null || code.isBlank()) {
            fluxo.setErro("O callback chegou sem code");
            fluxo.setSituacao(SituacaoFluxoEnum.ERRO);
        } else {
            trocar(fluxo, code);
        }
        fluxo.registrar(registro.chamadas());
        return destino;
    }

    public ResultadoDto<ResultadoFluxoDto> consultar(String state) {
        FluxoCodigo fluxo = fluxo(state);
        return new ResultadoDto<>(paraDto(fluxo), fluxo.linhaDoTempo(), registro.duracaoTotalMs());
    }

    /** Manda o mesmo code de novo: o Keycloak recusa, porque o code é de uso único. */
    public ResultadoDto<ResultadoFluxoDto> repetir(String state) {
        FluxoCodigo fluxo = fluxo(state);
        if (fluxo.getCode() == null) {
            throw new BadRequestException("Este fluxo ainda não recebeu um code: faça o login primeiro.");
        }
        trocar(fluxo, fluxo.getCode());
        fluxo.registrar(registro.chamadas());
        return registro.resultado(paraDto(fluxo));
    }

    private void trocar(FluxoCodigo fluxo, String code) {
        fluxo.setCode(code);
        fluxo.setTentativas(fluxo.getTentativas() + 1);
        RespostaKeycloak resposta = keycloak.executar(oidc.token(fluxo.getClient(),
                        "grant_type", "authorization_code",
                        "code", code,
                        "redirect_uri", fluxo.getRedirectUri(),
                        "code_verifier", fluxo.getCodeVerifier())
                .aceitar(400, 401));
        if (!resposta.sucesso()) {
            fluxo.setErro("O Keycloak recusou a troca do code (tentativa " + fluxo.getTentativas() + "): " + resposta.mensagemErro());
            if (fluxo.getTokens() == null) {
                fluxo.setSituacao(SituacaoFluxoEnum.ERRO);
            }
            return;
        }
        TokensDto tokens = TokensDto.de(resposta.getCorpo());
        fluxo.setTokens(tokens);
        fluxo.setClaimsAccess(JwtUtils.payload(tokens.getAccessToken()));
        fluxo.setClaimsId(tokens.getIdToken() != null ? JwtUtils.payload(tokens.getIdToken()) : null);
        fluxo.setUsuario(fluxo.getClaimsAccess().path("preferred_username").asString(null));
        fluxo.setSituacao(SituacaoFluxoEnum.CONCLUIDO);
        fluxo.setErro(null);
        if (fluxo.getClaimsId() != null && !fluxo.getNonce().equals(fluxo.getClaimsId().path("nonce").asString(null))) {
            fluxo.setErro("O nonce do ID token não é o que o backend gerou: descarte os tokens (replay)");
        }
    }

    private FluxoCodigo fluxo(String state) {
        return repositorio.buscar(state).orElseThrow(() ->
                new NotFoundException("Fluxo não encontrado: o state expirou (10 minutos) ou o backend reiniciou."));
    }

    private static ResultadoFluxoDto paraDto(FluxoCodigo fluxo) {
        return new ResultadoFluxoDto(fluxo.getState(), fluxo.getClient(), fluxo.getSituacao().name(), fluxo.getTentativas(),
                fluxo.getErro(), fluxo.getUsuario(), fluxo.getTokens(), fluxo.getClaimsAccess(), fluxo.getClaimsId());
    }

    /** O redirect_uri usa a origem do frontend que pediu (24400 no compose, 24401 no ng serve). */
    private String origemPermitida(String origemNavegador) {
        if (origemNavegador == null || origemNavegador.isBlank()) {
            return urlFrontend;
        }
        try {
            URI uri = URI.create(origemNavegador.trim());
            String origem = uri.getScheme() + "://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
            return origem.equals(urlFrontend) || origem.equals(urlFrontendDev()) ? origem : urlFrontend;
        } catch (IllegalArgumentException e) {
            return urlFrontend;
        }
    }

    private String urlFrontendDev() {
        int porta = Integer.parseInt(urlFrontend.replaceAll(".*:(\\d+).*", "$1"));
        return urlFrontend.replaceAll(":\\d+", ":" + (porta + 1));
    }
}
