package br.gov.mt.pjc.keycloaklab.features.fluxos.resources;

import br.gov.mt.pjc.keycloaklab.shared.util.PkceUtils;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class FluxosResourceTest {

    @Test
    void deveIniciarOFluxoComPkceS256EGuardarALinhaDoTempo() {
        ExtractableResponse<Response> inicio = given().contentType(ContentType.JSON).header("Origin", "http://localhost:24401")
                .body(Map.of("client", "lab-spa", "escopo", "openid profile", "acr", "senha", "prompt", "login"))
                .when().post("/v1/fluxos/codigo/iniciar").then()
                .statusCode(200)
                .body("dados.metodoDesafio", equalTo("S256"))
                .body("dados.redirectUri", equalTo("http://localhost:24401/v1/fluxos/callback"))
                .body("dados.urlAutorizacao", containsString("code_challenge_method=S256"))
                .body("dados.urlAutorizacao", containsString("acr_values=senha"))
                .body("chamadas[0].alvo", equalTo("NAVEGADOR"))
                .extract();
        assertEquals(PkceUtils.desafioS256(inicio.path("dados.codeVerifier")), inicio.path("dados.codeChallenge"));

        String state = inicio.path("dados.state");
        given().when().get("/v1/fluxos/codigo/" + state).then()
                .statusCode(200)
                .body("dados.situacao", equalTo("AGUARDANDO"))
                .body("chamadas[0].alvo", equalTo("NAVEGADOR"));

        // O Keycloak voltou com erro (ex.: usuário cancelou): o callback redireciona ao frontend e registra
        given().redirects().follow(false).header("Accept", "text/html")
                .when().get("/v1/fluxos/callback?state=" + state + "&error=access_denied&error_description=cancelado").then()
                .statusCode(302)
                .header("Location", equalTo("http://localhost:24401/fluxo-codigo?state=" + state));
        given().when().get("/v1/fluxos/codigo/" + state).then()
                .statusCode(200)
                .body("dados.situacao", equalTo("ERRO"))
                .body("dados.erro", containsString("access_denied"))
                .body("chamadas[1].caminho", containsString("/v1/fluxos/callback?state="));
    }

    @Test
    void deveRecusarStateDesconhecido() {
        given().redirects().follow(false).when().get("/v1/fluxos/callback?state=desconhecido&code=abc").then()
                .statusCode(400).body("mensagem", containsString("state desconhecido"));
        given().redirects().follow(false).header("Accept", "text/html").when().get("/v1/fluxos/callback?state=outro&code=abc").then()
                .statusCode(302).header("Location", containsString("/fluxo-codigo?erro=state-desconhecido"));
        given().when().get("/v1/fluxos/codigo/desconhecido").then().statusCode(404);
        given().contentType(ContentType.JSON).body(Map.of("client", "lab-servico"))
                .when().post("/v1/fluxos/codigo/iniciar").then().statusCode(400);
    }
}
