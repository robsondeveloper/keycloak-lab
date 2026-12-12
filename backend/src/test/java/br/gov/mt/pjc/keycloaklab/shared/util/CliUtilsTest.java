package br.gov.mt.pjc.keycloaklab.shared.util;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CliUtilsTest {

    private static final String KCADM = "docker exec keycloak-lab-keycloak /opt/keycloak/bin/kcadm.sh";
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deveTraduzirAAdminApiParaKcadm() {
        assertEquals(KCADM + " get clients -r lab -q clientId=lab-bff",
                CliUtils.kcadm("GET", "/admin/realms/lab/clients?clientId=lab-bff", null));
        assertEquals(KCADM + " get realms/lab", CliUtils.kcadm("GET", "/admin/realms/lab", null));
        assertEquals(KCADM + " delete users/123 -r lab", CliUtils.kcadm("DELETE", "/admin/realms/lab/users/123", null));
        assertEquals(KCADM + " update users/1/groups/2 -r lab -n -b '{}'",
                CliUtils.kcadm("PUT", "/admin/realms/lab/users/1/groups/2", null));
        assertEquals(KCADM + " create clients/9/client-secret -r lab",
                CliUtils.kcadm("POST", "/admin/realms/lab/clients/9/client-secret", null));
        assertEquals(KCADM + " create roles -r lab -b '{\"name\":\"gerente\"}'",
                CliUtils.kcadm("POST", "/admin/realms/lab/roles", json.readTree("{\"name\":\"gerente\"}")));
    }

    @Test
    void deveMascararSegredosNoCurlDeFormulario() {
        Map<String, String> formulario = new LinkedHashMap<>();
        formulario.put("grant_type", "client_credentials");
        formulario.put("client_id", "lab-servico");
        formulario.put("client_secret", "lab-servico-segredo-de-estudo");
        assertEquals("curl -s -X POST http://localhost:28400/realms/lab/protocol/openid-connect/token -d grant_type=client_credentials"
                        + " -d client_id=lab-servico -d client_secret=lab-••••",
                CliUtils.curlFormulario("http://localhost:28400/realms/lab/protocol/openid-connect/token", formulario, List.of()));
    }

    @Test
    void deveMontarCurlComBearerMascarado() {
        String token = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJhbmEifQ.c2lnbmF0dXJh";
        assertEquals("curl -s -H \"Authorization: Bearer eyJh••••\" http://localhost:28280/v1/protegido/pedidos",
                CliUtils.curl("GET", "http://localhost:28280/v1/protegido/pedidos", CliUtils.bearer(token), null));
        assertEquals("'a b'", CliUtils.delimitar("a b"));
        assertEquals("simples", CliUtils.delimitar("simples"));
    }
}
