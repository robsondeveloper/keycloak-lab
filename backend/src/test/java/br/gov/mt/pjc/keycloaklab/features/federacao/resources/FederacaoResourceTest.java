package br.gov.mt.pjc.keycloaklab.features.federacao.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class FederacaoResourceTest {

    @Test
    void deveMostrarOProvedorEmModoSomenteLeitura() {
        given().when().get("/v1/federacao/provedor").then()
                .statusCode(200)
                .body("dados.url", equalTo("ldap://lldap:3890"))
                .body("dados.modoEdicao", equalTo("READ_ONLY"))
                .body("dados.usersDn", equalTo("ou=people,dc=lab,dc=local"))
                .body("dados.mappers.nome", hasItem("grupos-ldap"));
    }

    @Test
    void deveEncontrarElisaPeloProtocoloLdap() {
        given().when().get("/v1/federacao/ldap?uid=elisa").then()
                .statusCode(200)
                .body("dados[0].dn", equalTo("uid=elisa,ou=people,dc=lab,dc=local"))
                .body("dados[0].email", equalTo("elisa@lab.local"))
                .body("chamadas.alvo", hasItems("LDAP"))
                .body("chamadas.metodo", hasItems("BIND", "SEARCH"))
                .body("chamadas.find { it.metodo == 'SEARCH' }.cli", containsString("ldapsearch -x -H ldap://localhost:23890"));
    }

    @Test
    void deveTrazerDiegoNaSincronizacao() {
        // Começa sem cópia local (em READ_ONLY, apagar no Keycloak não mexe no diretório)
        given().when().delete("/v1/federacao/importados").then().statusCode(200);
        given().when().get("/v1/federacao/usuarios").then()
                .statusCode(200)
                .body("dados.soNoLdap", hasItems("diego", "elisa"))
                .body("dados.noKeycloak.usuario", not(hasItem("diego")));

        given().contentType(ContentType.JSON).body(Map.of("tipo", "COMPLETA")).when().post("/v1/federacao/sincronizar").then()
                .statusCode(200)
                .body("dados.adicionados", greaterThanOrEqualTo(2))
                .body("dados.falhas", equalTo(0));

        given().when().get("/v1/federacao/usuarios").then()
                .statusCode(200)
                .body("dados.noKeycloak.usuario", hasItems("diego", "elisa"))
                .body("dados.soNoLdap", not(hasItem("diego")));
    }

    @Test
    void deveRecusarTrocaDeSenhaDeUsuarioDoLdapEmReadOnly() {
        given().contentType(ContentType.JSON).body(Map.of("tipo", "COMPLETA")).when().post("/v1/federacao/sincronizar").then().statusCode(200);
        given().contentType(ContentType.JSON).body(Map.of("usuario", "diego", "novaSenha", "outra-senha-123"))
                .when().post("/v1/federacao/senha").then()
                .statusCode(400)
                .body("mensagem", containsString("O Keycloak recusou"));
    }
}
