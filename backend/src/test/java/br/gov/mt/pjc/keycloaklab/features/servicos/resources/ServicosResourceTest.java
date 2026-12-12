package br.gov.mt.pjc.keycloaklab.features.servicos.resources;

import br.gov.mt.pjc.keycloaklab.apoio.KeycloakTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class ServicosResourceTest {

    @BeforeAll
    static void criarClienteRopc() {
        KeycloakTeste.criarClienteRopc();
    }

    @AfterAll
    static void removerClienteRopc() {
        KeycloakTeste.removerClienteRopc();
    }

    private static String tokenServico() {
        return given().when().post("/v1/servicos/token").then().statusCode(200).extract().path("dados.accessToken");
    }

    private static Map<String, Object> chamada(String metodo, String recurso, String token) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("metodo", metodo);
        corpo.put("recurso", recurso);
        corpo.put("token", token);
        return corpo;
    }

    @Test
    void deveEmitirTokenDeServicoComAudienciaEClientRole() {
        given().when().post("/v1/servicos/token").then()
                .statusCode(200)
                .body("dados.audiencia", hasItem("lab-api"))
                .body("dados.emitidoPara", equalTo("lab-servico"))
                .body("dados.papeisApi", hasItem("pedidos:ler"))
                .body("chamadas[0].corpo", equalTo("grant_type=client_credentials&client_id=lab-servico&client_secret=lab-••••"));
    }

    @Test
    void deveAplicarAutenticacaoEAutorizacaoNaApiProtegida() {
        String servico = tokenServico();
        given().contentType(ContentType.JSON).body(chamada("GET", "pedidos", null)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(401)).body("dados.wwwAuthenticate", startsWith("Bearer"));
        given().contentType(ContentType.JSON).body(chamada("GET", "pedidos", servico)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(200)).body("dados.corpo.quem", equalTo("service-account-lab-servico"));
        given().contentType(ContentType.JSON).body(chamada("POST", "pedidos", servico)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(403));

        String carla = KeycloakTeste.tokenUsuario("carla", "senha-carla-123");
        given().contentType(ContentType.JSON).body(chamada("POST", "pedidos", carla)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(403)).body("chamadas[0].identidade", equalTo("token eyJh•••• (carla)"));
        given().contentType(ContentType.JSON).body(chamada("GET", "pedidos", carla)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(200)).body("dados.corpo.pedidos.cliente", not(hasItem("diego")));

        String bruno = KeycloakTeste.tokenUsuario("bruno", "senha-bruno-123");
        given().contentType(ContentType.JSON).body(chamada("POST", "pedidos", bruno)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(201)).body("dados.corpo.criadoPor", equalTo("bruno"));
        given().contentType(ContentType.JSON).body(chamada("GET", "relatorios", bruno)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(403));

        String ana = KeycloakTeste.tokenUsuario("ana", "senha-ana-123");
        given().contentType(ContentType.JSON).body(chamada("GET", "relatorios", ana)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(200));
        // gerente é composto: inclui vendedor, então ana também registra pedidos
        given().contentType(ContentType.JSON).body(chamada("POST", "pedidos", ana)).when().post("/v1/servicos/chamar").then()
                .statusCode(200).body("dados.status", equalTo(201));
    }

    @Test
    void deveRecusarTokenSemAAudienciaDaApi() {
        try {
            given().contentType(ContentType.JSON).body(Map.of("ligada", false)).when().put("/v1/servicos/audiencia").then()
                    .statusCode(200).body("dados.ligada", equalTo(false));
            String semAudiencia = tokenServico();
            given().when().post("/v1/servicos/token").then().body("dados.audiencia", not(hasItem("lab-api")));
            given().contentType(ContentType.JSON).body(chamada("GET", "pedidos", semAudiencia)).when().post("/v1/servicos/chamar").then()
                    .statusCode(200).body("dados.status", equalTo(401));
        } finally {
            given().contentType(ContentType.JSON).body(Map.of("ligada", true)).when().put("/v1/servicos/audiencia").then()
                    .statusCode(200).body("dados.ligada", equalTo(true));
        }
    }

    @Test
    void deveRecusarTrocaDeTokenEmitidoParaOutroClient() {
        String servico = tokenServico();
        given().contentType(ContentType.JSON).body(Map.of("subjectToken", servico, "audiencia", "lab-api"))
                .when().post("/v1/servicos/troca").then()
                // o subject_token foi emitido para lab-servico e não tem lab-bff no aud
                .statusCode(403)
                .body("mensagem", org.hamcrest.Matchers.containsString("negou"))
                .body("chamadas[0].corpo", startsWith("grant_type=urn:ietf:params:oauth:grant-type:token-exchange&subject_token=eyJh••••"));
    }
}
