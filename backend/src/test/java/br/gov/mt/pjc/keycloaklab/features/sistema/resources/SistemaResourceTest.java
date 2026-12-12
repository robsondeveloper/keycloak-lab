package br.gov.mt.pjc.keycloaklab.features.sistema.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class SistemaResourceTest {

    @Test
    void deveMostrarORealmPreparadoEAPreparacaoIdempotente() {
        given().when().get("/v1/sistema/saude").then()
                .statusCode(200)
                .body("dados.estado", equalTo("ATIVO"))
                .body("dados.versao", notNullValue())
                .body("chamadas[0].caminho", equalTo("/realms/lab"));

        given().when().get("/v1/sistema/status").then()
                .statusCode(200)
                .body("dados.versao", startsWith("26."))
                .body("dados.discovery.issuer", equalTo("http://localhost:28400/realms/lab"))
                .body("dados.discovery.codeChallengeMethods", hasItem("S256"))
                .body("dados.discovery.grantTypes", hasItems("authorization_code", "client_credentials",
                        "urn:ietf:params:oauth:grant-type:device_code", "urn:ietf:params:oauth:grant-type:token-exchange"))
                .body("dados.realm.forcaBruta", equalTo(true))
                .body("dados.realm.falhasMaximas", equalTo(5))
                .body("dados.realm.remetenteEmail", equalTo("nao-responda@lab.local"))
                .body("dados.dependencias.estado", everyItem(equalTo("ATIVO")));

        // O preparar já rodou na subida: rodar de novo não cria nada
        given().contentType(ContentType.JSON).when().post("/v1/sistema/preparar").then()
                .statusCode(200)
                .body("dados.passos.situacao", everyItem(in(new String[]{"JA_EXISTIA", "ATUALIZADO"})))
                .body("dados.passos.situacao", not(hasItem("CRIADO")))
                .body("chamadas[0].cli", startsWith("docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh config credentials"))
                .body("chamadas[0].corpo", not(org.hamcrest.Matchers.containsString("admin-lab-senha")));

        given().when().get("/v1/sistema/credenciais").then()
                .statusCode(200)
                .body("dados.usuarios.usuario", hasItems("ana", "bruno", "carla", "diego", "elisa"))
                .body("dados.clients.clientId", hasItems("lab-spa", "lab-bff", "lab-servico", "lab-dispositivo", "lab-api"))
                .body("dados.admin.usuario", equalTo("admin"));
    }
}
