package br.gov.mt.pjc.keycloaklab.shared.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PkceUtilsTest {

    @Test
    void deveCalcularODesafioS256DoExemploDaRfc7636() {
        // RFC 7636, apêndice B
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
                PkceUtils.desafioS256("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"));
    }

    @Test
    void deveGerarVerifiersAleatoriosNoFormatoDaRfc() {
        String um = PkceUtils.gerarVerifier();
        String outro = PkceUtils.gerarVerifier();
        assertNotEquals(um, outro);
        assertTrue(um.length() >= 43 && um.length() <= 128, "43 a 128 caracteres");
        assertTrue(um.matches("^[A-Za-z0-9_-]+$"), "base64url sem padding");
    }
}
