package br.gov.mt.pjc.keycloaklab.features.dispositivo.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class DispositivoResourceTest {

    @Test
    void deveIniciarOFluxoDeDispositivoEFicarPendente() {
        String id = given().contentType(ContentType.JSON).body(Map.of()).when().post("/v1/dispositivo/iniciar").then()
                .statusCode(200)
                .body("dados.userCode", matchesPattern("^[A-Z]{4}-[A-Z]{4}$"))
                .body("dados.verificationUri", equalTo("http://localhost:28400/realms/lab/device"))
                .body("dados.verificationUriComplete", startsWith("http://localhost:28400/realms/lab/device?user_code="))
                .body("chamadas[0].resposta", matchesPattern(".*\"device_code\":\"[^\"]{4}••••\".*"))
                .extract().path("dados.id");

        given().when().post("/v1/dispositivo/" + id + "/consultar").then()
                .statusCode(200)
                .body("dados.situacao", equalTo("PENDENTE"))
                .body("dados.erro", equalTo("authorization_pending"))
                .body("chamadas[0].status", equalTo(400))
                .body("chamadas[0].erro", equalTo(null));

        given().when().post("/v1/dispositivo/naoexiste123/consultar").then().statusCode(404);
    }
}
