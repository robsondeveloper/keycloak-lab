package br.gov.mt.pjc.keycloaklab.features.usuarios.resources;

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
import static org.hamcrest.Matchers.not;

@QuarkusTest
class UsuariosResourceTest {

    private static final String USUARIO = "teste-usuario";

    private static void removerSeExistir() {
        List<Map<String, Object>> usuarios = given().when().get("/v1/usuarios").then().statusCode(200).extract().path("dados");
        usuarios.stream().filter(u -> USUARIO.equals(u.get("usuario")))
                .forEach(u -> given().when().delete("/v1/usuarios/" + u.get("id")).then().statusCode(200));
    }

    @Test
    void deveListarGruposEPapeisComposto() {
        given().when().get("/v1/usuarios/grupos").then()
                .statusCode(200)
                .body("dados.caminho", hasItems("/clientes", "/vendas", "/gerencia"))
                .body("dados.find { it.nome == 'gerencia' }.papeisRealm", hasItem("gerente"));
        given().when().get("/v1/usuarios/papeis").then()
                .statusCode(200)
                .body("dados.find { it.nome == 'gerente' }.compostos", hasItem("vendedor"));
    }

    @Test
    void deveCriarUsuarioComGrupoEMostrarOTokenQueSeriaEmitido() {
        removerSeExistir();
        given().contentType(ContentType.JSON)
                .body(Map.of("usuario", USUARIO, "email", USUARIO + "@lab.local", "senha", "fraca", "grupo", "/clientes"))
                .when().post("/v1/usuarios").then()
                .statusCode(400)
                .body("mensagem", containsString("O Keycloak recusou"));

        String id = given().contentType(ContentType.JSON)
                .body(Map.of("usuario", USUARIO, "email", USUARIO + "@lab.local", "senha", "senha-teste-123", "grupo", "/clientes"))
                .when().post("/v1/usuarios").then()
                .statusCode(200)
                .body("dados.origem", equalTo("LOCAL"))
                .body("dados.grupos", hasItem("/clientes"))
                .body("chamadas.find { it.metodo == 'POST' }.corpo", containsString("\"value\":\"senh••••\""))
                .extract().path("dados.id");
        try {
            given().when().get("/v1/usuarios/" + id + "/token-exemplo?client=lab-bff").then()
                    .statusCode(200)
                    .body("dados.papeisRealm", hasItem("cliente"))
                    .body("dados.papeisRealm", not(hasItem("vendedor")))
                    .body("dados.audiencia", hasItem("lab-api"));

            given().contentType(ContentType.JSON).body(Map.of("papel", "vendedor")).when().post("/v1/usuarios/" + id + "/papeis").then()
                    .statusCode(200).body("dados.papeisRealm", hasItem("vendedor"));
            given().when().get("/v1/usuarios/" + id + "/token-exemplo?client=lab-bff").then()
                    .statusCode(200).body("dados.papeisRealm", hasItem("vendedor"));

            given().contentType(ContentType.JSON).body(Map.of("departamento", "compras")).when().put("/v1/usuarios/" + id + "/atributos").then()
                    .statusCode(200).body("dados.atributos.departamento", hasItem("compras"));
            try {
                given().contentType(ContentType.JSON).body(Map.of("ligado", true)).when().put("/v1/usuarios/mapper-departamento").then()
                        .statusCode(200).body("dados.ligado", equalTo(true));
                given().when().get("/v1/usuarios/" + id + "/token-exemplo?client=lab-bff").then()
                        .statusCode(200).body("dados.departamento", equalTo("compras"));
            } finally {
                given().contentType(ContentType.JSON).body(Map.of("ligado", false)).when().put("/v1/usuarios/mapper-departamento").then()
                        .statusCode(200).body("dados.ligado", equalTo(false));
            }
        } finally {
            given().when().delete("/v1/usuarios/" + id).then().statusCode(200).body("dados.removido", equalTo(true));
        }
    }

    @Test
    void deveValidarAsEntradas() {
        given().contentType(ContentType.JSON).body(Map.of("usuario", "Inválido!", "email", "x", "senha", "a"))
                .when().post("/v1/usuarios").then().statusCode(400);
        given().when().delete("/v1/usuarios/nao-e-uuid").then().statusCode(400);
    }
}
