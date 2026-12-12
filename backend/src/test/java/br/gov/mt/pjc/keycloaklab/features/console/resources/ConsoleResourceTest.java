package br.gov.mt.pjc.keycloaklab.features.console.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
class ConsoleResourceTest {

    private static Map<String, Object> pedido(String metodo, String caminho) {
        return Map.of("metodo", metodo, "caminho", caminho);
    }

    @Test
    void deveExecutarChamadasEDevolverErrosDoKeycloakEmDados() {
        given().contentType(ContentType.JSON).body(pedido("GET", "/admin/realms/lab/clients?clientId=lab-bff"))
                .when().post("/v1/console").then()
                .statusCode(200)
                .body("dados.status", equalTo(200))
                .body("dados.resposta.clientId", hasItem("lab-bff"))
                .body("chamadas[0].cli", equalTo("docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh get clients -r lab -q clientId=lab-bff"));
        given().contentType(ContentType.JSON).body(pedido("GET", "/admin/realms/lab/users/00000000-0000-0000-0000-000000000000"))
                .when().post("/v1/console").then()
                .statusCode(200)
                .body("dados.status", equalTo(404));
        given().contentType(ContentType.JSON).body(pedido("GET", "/realms/lab/.well-known/openid-configuration"))
                .when().post("/v1/console").then()
                .statusCode(200)
                .body("dados.resposta.issuer", equalTo("http://localhost:28400/realms/lab"))
                .body("chamadas[0].identidade", equalTo("sem autenticação"));
    }

    @Test
    void deveBloquearOperacoesQueDestruiriamOLab() {
        given().contentType(ContentType.JSON).body(pedido("DELETE", "/admin/realms/lab"))
                .when().post("/v1/console").then().statusCode(400).body("mensagem", containsString("Recriar"));
        given().contentType(ContentType.JSON).body(pedido("PUT", "/admin/realms/master"))
                .when().post("/v1/console").then().statusCode(400).body("mensagem", containsString("master"));
        given().contentType(ContentType.JSON).body(pedido("POST", "/admin/realms"))
                .when().post("/v1/console").then().statusCode(400);
        given().contentType(ContentType.JSON).body(pedido("POST", "/admin/realms/lab/partial-import"))
                .when().post("/v1/console").then().statusCode(400).body("mensagem", containsString("partial-import"));
        given().contentType(ContentType.JSON).body(pedido("GET", "/health/ready"))
                .when().post("/v1/console").then().statusCode(400);
        given().contentType(ContentType.JSON).body(pedido("GET", "/admin/realms/master/users"))
                .when().post("/v1/console").then().statusCode(200);
    }
}
