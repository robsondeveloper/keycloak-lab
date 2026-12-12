package br.gov.mt.pjc.keycloaklab.features.autenticacao.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class AutenticacaoResourceTest {

    @Test
    void deveEnviarEmailDeAcoesQueChegaAoMailpit() {
        given().when().delete("/v1/autenticacao/emails").then().statusCode(200);
        String id = given().contentType(ContentType.JSON)
                .body(Map.of("usuario", "carla", "acoes", List.of("UPDATE_PASSWORD"), "validadeSegundos", 600))
                .when().post("/v1/autenticacao/acoes-email").then()
                .statusCode(200)
                .body("dados.email", equalTo("carla@lab.local"))
                .body("dados.mensagem.de", equalTo("nao-responda@lab.local"))
                .body("dados.link", startsWith("http://localhost:28400/realms/lab/login-actions/action-token?key="))
                .body("chamadas.alvo", hasItems("KEYCLOAK", "MAILPIT"))
                .extract().path("dados.mensagem.id");
        given().when().get("/v1/autenticacao/emails?para=carla@lab.local").then()
                .statusCode(200).body("dados.id", hasItem(id));
        given().when().get("/v1/autenticacao/emails/" + id).then()
                .statusCode(200).body("dados.texto", containsString("Atualizar Senha"));
    }

    @Test
    void deveMostrarForcaBrutaAcoesECredenciais() {
        given().when().delete("/v1/autenticacao/forca-bruta/carla").then()
                .statusCode(200).body("dados.bloqueado", equalTo(false)).body("dados.falhas", equalTo(0));
        given().when().get("/v1/autenticacao/acoes-requeridas").then()
                .statusCode(200).body("dados.alias", hasItems("CONFIGURE_TOTP", "UPDATE_PASSWORD", "VERIFY_EMAIL"));
        try {
            given().contentType(ContentType.JSON).body(Map.of("acoes", List.of("CONFIGURE_TOTP")))
                    .when().put("/v1/autenticacao/usuarios/bruno/acoes").then()
                    .statusCode(200).body("dados.acoesRequeridas", hasItem("CONFIGURE_TOTP"));
        } finally {
            given().contentType(ContentType.JSON).body(Map.of("acoes", List.of()))
                    .when().put("/v1/autenticacao/usuarios/bruno/acoes").then()
                    .statusCode(200).body("dados.acoesRequeridas.size()", equalTo(0));
        }
        given().when().get("/v1/autenticacao/usuarios/bruno").then()
                .statusCode(200).body("dados.credenciais.tipo", hasItem("password"));
    }

    @Test
    void deveMostrarOFluxoDeStepUp() {
        given().when().get("/v1/autenticacao/step-up").then()
                .statusCode(200)
                .body("dados.usadoPor", hasItem("lab-bff"))
                .body("dados.mapaAcr.senha", equalTo(1))
                .body("dados.mapaAcr.mfa", equalTo(2))
                .body("dados.execucoes.provedor", hasItems("auth-cookie", "auth-otp-form", "conditional-level-of-authentication"))
                .body("dados.alias", notNullValue());
    }
}
