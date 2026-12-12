package br.gov.mt.pjc.keycloaklab.shared.util;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MascaraUtilsTest {

    private static final String JWT = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJhbmEifQ.c2lnbmF0dXJh";
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deveMostrarSoOsQuatroPrimeirosCaracteres() {
        assertEquals("eyJh••••", MascaraUtils.mascarar(JWT));
        assertEquals("lab-••••", MascaraUtils.mascarar("lab-bff-segredo-de-estudo"));
        assertEquals("••••", MascaraUtils.mascarar("curto"));
    }

    @Test
    void deveMascararCamposSensiveisEJwtsEmQualquerLugarDoJson() {
        JsonNode original = json.readTree("""
                {"access_token":"%s","expires_in":300,"client_secret":"lab-bff-segredo-de-estudo",
                 "credentials":[{"type":"password","value":"senha-ana-123"}],"lista":["%s"],"nome":"ana"}
                """.formatted(JWT, JWT));
        JsonNode mascarado = MascaraUtils.mascarar(original);
        assertEquals("eyJh••••", mascarado.path("access_token").asString());
        assertEquals(300, mascarado.path("expires_in").asInt());
        assertEquals("lab-••••", mascarado.path("client_secret").asString());
        assertEquals("senh••••", mascarado.path("credentials").path(0).path("value").asString());
        assertEquals("eyJh••••", mascarado.path("lista").path(0).asString());
        assertEquals("ana", mascarado.path("nome").asString());
        assertEquals(JWT, original.path("access_token").asString(), "o original não muda");
    }

    @Test
    void deveMascararFormularioUrlECabecalhos() {
        assertEquals("grant_type=authorization_code&code=abcd••••&code_verifier=dBjf••••",
                MascaraUtils.mascararFormulario("grant_type=authorization_code&code=abcdefghij&code_verifier=dBjftJeZ4CVP-mB92K27"));
        assertEquals("/v1/fluxos/callback?code=0f1e••••&state=xyz",
                MascaraUtils.mascararUrl("/v1/fluxos/callback?code=0f1e2d3c4b5a&state=xyz"));
        assertEquals("Bearer eyJh••••", MascaraUtils.mascararCabecalho("Authorization", "Bearer " + JWT));
        assertEquals("KEYCLOAK_IDENTITY=eyJh••••; Path=/", MascaraUtils.mascararCabecalho("Set-Cookie", "KEYCLOAK_IDENTITY=eyJhbGciOi; Path=/"));
        assertEquals("token eyJh•••• no texto", MascaraUtils.mascararJwtsNoTexto("token " + JWT + " no texto"));
    }

    @Test
    void deveReconhecerJwtETruncarTextosLongos() {
        assertTrue(MascaraUtils.pareceJwt(JWT));
        assertFalse(MascaraUtils.pareceJwt("abc.def.ghi"));
        String truncado = MascaraUtils.truncar("x".repeat(4010));
        assertTrue(truncado.endsWith("… (+10 caracteres)"));
        assertEquals(4000 + "… (+10 caracteres)".length(), truncado.length());
    }
}
