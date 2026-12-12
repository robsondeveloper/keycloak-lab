package br.gov.mt.pjc.keycloaklab.features.tokens.resources;

import br.gov.mt.pjc.keycloaklab.apoio.KeycloakTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class TokensResourceTest {

    private static String tokenServico() {
        return given().when().post("/v1/servicos/token").then().statusCode(200).extract().path("dados.accessToken");
    }

    @Test
    void deveConferirAAssinaturaPelaJwksEDetectarAdulteracao() {
        String token = tokenServico();
        given().contentType(ContentType.JSON).body(Map.of("token", token)).when().post("/v1/tokens/decodificar").then()
                .statusCode(200)
                .body("dados.assinaturaValida", equalTo(true))
                .body("dados.algoritmo", equalTo("RS256"))
                .body("dados.chave.kty", equalTo("RSA"))
                .body("dados.segundosRestantes", greaterThan(0))
                .body("chamadas[0].caminho", equalTo("/realms/lab/protocol/openid-connect/certs"));

        String[] partes = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8)
                .replace("\"lab-servico\"", "\"lab-hacker\"");
        String adulterado = partes[0] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + "." + partes[2];
        given().contentType(ContentType.JSON).body(Map.of("token", adulterado)).when().post("/v1/tokens/decodificar").then()
                .statusCode(200)
                .body("dados.assinaturaValida", equalTo(false))
                .body("dados.motivo", containsString("NÃO confere"));
    }

    @Test
    void deveIntrospectarERevogar() {
        KeycloakTeste.criarClienteRopc();
        try {
            String token = KeycloakTeste.tokenUsuario("carla", "senha-carla-123");
            given().contentType(ContentType.JSON).body(Map.of("token", token)).when().post("/v1/tokens/introspectar").then()
                    .statusCode(200).body("dados.ativo", equalTo(true)).body("dados.resposta.preferred_username", equalTo("carla"));
            given().contentType(ContentType.JSON).body(Map.of("token", token)).when().post("/v1/tokens/userinfo").then()
                    .statusCode(200).body("dados.status", equalTo(200)).body("dados.corpo.preferred_username", equalTo("carla"));

            // Revoga pelo console (formulário), em nome do client que recebeu o token
            given().contentType(ContentType.JSON).body(Map.of("metodo", "POST", "caminho", "/realms/lab/protocol/openid-connect/revoke",
                            "formato", "FORM", "corpo", "client_id=" + KeycloakTeste.CLIENT_ROPC + "&token_type_hint=access_token&token=" + token))
                    .when().post("/v1/console").then()
                    .statusCode(200).body("dados.status", equalTo(200));

            given().contentType(ContentType.JSON).body(Map.of("token", token)).when().post("/v1/tokens/introspectar").then()
                    .statusCode(200).body("dados.ativo", equalTo(false));
        } finally {
            KeycloakTeste.removerClienteRopc();
        }
    }

    @Test
    void deveMontarAUrlDeLogoutEValidarEntradas() {
        String token = tokenServico();
        given().contentType(ContentType.JSON).body(Map.of("idToken", token)).when().post("/v1/tokens/logout").then()
                .statusCode(200)
                .body("dados.url", containsString("/realms/lab/protocol/openid-connect/logout?id_token_hint="))
                .body("chamadas[0].alvo", equalTo("NAVEGADOR"))
                .body("chamadas[0].cli", containsString("id_token_hint=eyJh••••"));
        given().contentType(ContentType.JSON).body(Map.of("token", "nao-e-jwt")).when().post("/v1/tokens/decodificar").then()
                .statusCode(400);
        given().contentType(ContentType.JSON).body(Map.of("refreshToken", token, "client", "lab-spa")).when().post("/v1/tokens/renovar").then()
                .statusCode(400).body("mensagem", notNullValue());
    }
}
