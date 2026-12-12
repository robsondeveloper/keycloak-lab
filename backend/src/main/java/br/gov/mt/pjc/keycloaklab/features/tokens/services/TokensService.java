package br.gov.mt.pjc.keycloaklab.features.tokens.services;

import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.AnatomiaTokenDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.ChaveDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.IntrospeccaoDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.PartesTokenDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.RespostaApiDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.RevogacaoDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.TokensRenovadosDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.UrlNavegadorDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.OidcLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.VerificadorJwt;
import br.gov.mt.pjc.keycloaklab.shared.util.JsonUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.MascaraUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@ApplicationScoped
public class TokensService {

    @Inject
    KeycloakClient keycloak;

    @Inject
    OidcLab oidc;

    @Inject
    VerificadorJwt verificador;

    @Inject
    RegistroChamadas registro;

    @ConfigProperty(name = "lab.frontend.url")
    String urlFrontend;

    /** Separa as três partes, decodifica e confere a assinatura com a chave pública da JWKS. */
    public ResultadoDto<AnatomiaTokenDto> decodificar(String token) {
        JwtUtils.Partes partes = JwtUtils.partes(token);
        VerificadorJwt.Verificacao verificacao = verificador.verificar(token);
        JsonNode payload = partes.payload();
        Instant emitido = JsonUtils.instante(payload, "iat");
        Instant expira = JsonUtils.instante(payload, "exp");
        ChaveDto chave = null;
        if (verificacao.chave() != null) {
            JsonNode jwk = verificacao.chave();
            String modulo = jwk.path("n").asString(jwk.path("x").asString(null));
            chave = new ChaveDto(jwk.path("kid").asString(null), jwk.path("kty").asString(null), jwk.path("alg").asString(null),
                    jwk.path("use").asString(null), modulo == null ? null : modulo.substring(0, Math.min(24, modulo.length())) + "…");
        }
        return registro.resultado(new AnatomiaTokenDto(
                partes.cabecalho(), payload,
                new PartesTokenDto(partes.cabecalhoB64(), partes.payloadB64(), partes.assinaturaB64()),
                partes.cabecalho().path("alg").asString(null),
                partes.cabecalho().path("kid").asString(null),
                payload.path("typ").asString(null),
                verificacao.valida(), verificacao.motivo(), chave, emitido, expira,
                expira == null ? null : Duration.between(Instant.now(), expira).toSeconds()));
    }

    /** RFC 7662: quem pergunta é o resource server (lab-api, confidencial). */
    public ResultadoDto<IntrospeccaoDto> introspectar(String token) {
        JsonNode resposta = keycloak.exigir(oidc.post(Lab.INTROSPECT, Lab.CLIENT_API, "token", token)).getCorpo();
        return registro.resultado(new IntrospeccaoDto(resposta.path("active").asBoolean(), resposta));
    }

    public ResultadoDto<RespostaApiDto> userinfo(String token) {
        RespostaKeycloak resposta = keycloak.executar(RequisicaoKeycloak.get(Lab.USERINFO).token(token).aceitar(400, 401, 403));
        return registro.resultado(new RespostaApiDto(resposta.getStatus(), resposta.getCorpo()));
    }

    /** grant_type=refresh_token. O refresh token só vale para o client que o recebeu. */
    public ResultadoDto<TokensRenovadosDto> renovar(String refreshToken, String client) {
        JsonNode resposta = keycloak.exigir(oidc.token(client, "grant_type", "refresh_token", "refresh_token", refreshToken)).getCorpo();
        TokensDto tokens = TokensDto.de(resposta);
        return registro.resultado(new TokensRenovadosDto(tokens, JwtUtils.payload(tokens.getAccessToken()), JwtUtils.payload(refreshToken)));
    }

    /** RFC 7009. O Keycloak responde 200 até para token desconhecido (para não vazar informação). */
    public ResultadoDto<RevogacaoDto> revogar(String token, String tipo, String client) {
        keycloak.exigir(oidc.post(Lab.REVOKE, client, "token", token, "token_type_hint", tipo));
        return registro.resultado(new RevogacaoDto(true, tipo));
    }

    /** RP-Initiated Logout: só monta a URL; quem a abre é o navegador (para o cookie de SSO ir junto). */
    public ResultadoDto<UrlNavegadorDto> logout(String idToken) {
        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("id_token_hint", idToken);
        parametros.put("post_logout_redirect_uri", urlFrontend + "/tokens");
        String consulta = KeycloakClient.codificar(parametros);
        String url = keycloak.urlPublica() + Lab.LOGOUT + "?" + consulta;
        registro.registrar(keycloak.chamadaNavegador(MascaraUtils.mascararUrl(url), MascaraUtils.mascararUrl(Lab.LOGOUT + "?" + consulta),
                null, "O navegador abre esta URL: o Keycloak encerra a sessão SSO, avisa os clients (backchannel) e volta ao lab"));
        return registro.resultado(new UrlNavegadorDto(url));
    }
}
