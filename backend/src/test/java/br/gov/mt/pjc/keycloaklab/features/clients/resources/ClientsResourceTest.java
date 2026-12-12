package br.gov.mt.pjc.keycloaklab.features.clients.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class ClientsResourceTest {

    @Test
    void deveListarOsCincoClientsComSeusTipos() {
        given().when().get("/v1/clients").then()
                .statusCode(200)
                .body("dados.clientId", hasItems("lab-spa", "lab-bff", "lab-servico", "lab-dispositivo", "lab-api"))
                .body("dados.find { it.clientId == 'lab-spa' }.publico", equalTo(true))
                .body("dados.find { it.clientId == 'lab-spa' }.pkce", equalTo("S256"))
                .body("dados.find { it.clientId == 'lab-bff' }.tokenExchange", equalTo(true))
                .body("dados.find { it.clientId == 'lab-servico' }.contasServico", equalTo(true))
                .body("dados.find { it.clientId == 'lab-dispositivo' }.dispositivo", equalTo(true));

        given().when().get("/v1/clients/lab-bff").then()
                .statusCode(200)
                .body("dados.escoposPadrao", hasItem("lab-api-audience"))
                .body("dados.backchannelLogoutUrl", containsString("/v1/fluxos/backchannel-logout"));
    }

    @Test
    void deveRecusarSegredoDeClientPublicoEValidarOClientId() {
        given().when().get("/v1/clients/lab-spa/segredo").then()
                .statusCode(400)
                .body("mensagem", containsString("público"));
        given().when().get("/v1/clients/outro-client").then().statusCode(400);
    }

    @Test
    void deveRotacionarOSegredoEDerrubarQuemUsaOAntigo() {
        try {
            given().when().post("/v1/clients/lab-servico/segredo").then()
                    .statusCode(200)
                    .body("dados.igualAoDoLab", equalTo(false))
                    .body("chamadas[0].resposta", not(containsString("lab-servico-segredo")));
            // O backend continua mandando o segredo antigo: o Keycloak recusa o client
            given().when().post("/v1/servicos/token").then()
                    .statusCode(401)
                    .body("mensagem", containsString("unauthorized_client"));
        } finally {
            given().when().post("/v1/clients/lab-servico/segredo/restaurar").then()
                    .statusCode(200)
                    .body("dados.igualAoDoLab", equalTo(true));
        }
        given().when().post("/v1/servicos/token").then().statusCode(200);
    }
}
