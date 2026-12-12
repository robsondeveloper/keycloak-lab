package br.gov.mt.pjc.keycloaklab.features.eventos.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class EventosResourceTest {

    @Test
    void deveListarEventosESessoes() {
        given().when().post("/v1/servicos/token").then().statusCode(200);
        given().when().get("/v1/eventos/login?tipo=CLIENT_LOGIN&max=5").then()
                .statusCode(200)
                .body("dados.tipo", hasItem("CLIENT_LOGIN"))
                .body("dados.client", hasItem("lab-servico"));
        given().when().get("/v1/eventos/admin?max=5").then()
                .statusCode(200)
                .body("dados[0].operacao", notNullValue())
                .body("dados[0].autor", equalTo("admin"));
        given().when().get("/v1/eventos/sessoes").then().statusCode(200);
        given().when().get("/v1/eventos/login?tipo=invalido").then().statusCode(400);
    }

    @Test
    void deveRecusarLogoutTokenMalformadoNoBackchannel() {
        given().contentType(ContentType.URLENC).formParam("logout_token", "nao-e-jwt")
                .when().post("/v1/fluxos/backchannel-logout").then()
                .statusCode(400)
                .body("mensagem", containsString("invalid_request"));
        given().when().delete("/v1/eventos/backchannel").then().statusCode(200);
        given().when().get("/v1/eventos/backchannel").then().statusCode(200).body("dados.size()", equalTo(0));
    }
}
