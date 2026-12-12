package br.gov.mt.pjc.keycloaklab.shared.ldap;

import org.junit.jupiter.api.Test;

import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PasswordModifyTest {

    @Test
    void deveCodificarOPedidoEmBerComoNaRfc3062() {
        LdapClient.PasswordModify pedido = new LdapClient.PasswordModify("uid=a", "xy");
        // SEQUENCE(30) len 0b { [0](80) len 5 "uid=a" ; [2](82) len 2 "xy" }
        assertEquals("300b80057569643d61820278 79".replace(" ", ""), HexFormat.of().formatHex(pedido.getEncodedValue()));
        assertEquals("1.3.6.1.4.1.4203.1.11.1", pedido.getID());
    }
}
