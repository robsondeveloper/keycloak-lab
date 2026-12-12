package br.gov.mt.pjc.keycloaklab.apoio;

import io.restassured.http.ContentType;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Apoio dos testes: fala direto com o Keycloak do compose (porta publicada 28400). Os usuários do lab
 * não têm ROPC (grant password) habilitado em nenhum client; para obter tokens de pessoas sem navegador,
 * os testes criam o client temporário {@code teste-ropc} e o removem no fim.
 */
public final class KeycloakTeste {

    public static final String URL = System.getProperty("keycloak.url.teste", "http://localhost:28400");
    public static final String CLIENT_ROPC = "teste-ropc";

    private KeycloakTeste() {
    }

    public static String tokenAdmin() {
        return given().formParam("grant_type", "password").formParam("client_id", "admin-cli")
                .formParam("username", "admin").formParam("password", "admin-lab-senha")
                .post(URL + "/realms/master/protocol/openid-connect/token")
                .then().statusCode(200).extract().path("access_token");
    }

    /** Cria (se preciso) o client público teste-ropc com grant password e o scope de audiência do lab. */
    public static void criarClienteRopc() {
        String admin = tokenAdmin();
        List<Object> existentes = given().auth().oauth2(admin).queryParam("clientId", CLIENT_ROPC)
                .get(URL + "/admin/realms/lab/clients").then().statusCode(200).extract().path("$");
        if (!existentes.isEmpty()) {
            return;
        }
        given().auth().oauth2(admin).contentType(ContentType.JSON)
                .body(Map.of(
                        "clientId", CLIENT_ROPC,
                        "name", "Client temporário dos testes (ROPC)",
                        "publicClient", true,
                        "standardFlowEnabled", false,
                        "directAccessGrantsEnabled", true,
                        "defaultClientScopes", List.of("lab-api-audience", "profile", "email", "roles", "basic", "acr", "web-origins")))
                .post(URL + "/admin/realms/lab/clients").then().statusCode(201);
    }

    public static void removerClienteRopc() {
        String admin = tokenAdmin();
        List<String> ids = given().auth().oauth2(admin).queryParam("clientId", CLIENT_ROPC)
                .get(URL + "/admin/realms/lab/clients").then().statusCode(200).extract().path("id");
        for (String id : ids) {
            given().auth().oauth2(admin).delete(URL + "/admin/realms/lab/clients/" + id).then().statusCode(204);
        }
    }

    /** Access token de uma pessoa pelo grant password no client teste-ropc. */
    public static String tokenUsuario(String usuario, String senha) {
        return given().formParam("grant_type", "password").formParam("client_id", CLIENT_ROPC)
                .formParam("username", usuario).formParam("password", senha).formParam("scope", "openid")
                .post(URL + "/realms/lab/protocol/openid-connect/token")
                .then().statusCode(200).extract().path("access_token");
    }
}
