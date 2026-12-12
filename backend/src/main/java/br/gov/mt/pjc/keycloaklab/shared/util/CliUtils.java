package br.gov.mt.pjc.keycloaklab.shared.util;

import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import tools.jackson.databind.JsonNode;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Monta a linha de comando equivalente a uma chamada:
 *
 * <ul>
 *   <li>Admin REST API → {@code kcadm.sh} dentro do container (depois de {@code kcadm.sh config credentials});</li>
 *   <li>endpoints de protocolo OIDC, Mailpit, GraphQL do LLDAP e API protegida → {@code curl} no host.</li>
 * </ul>
 *
 * Valores sensíveis saem mascarados, como no resto do terminal.
 */
public final class CliUtils {

    private static final String PREFIXO_ADMIN_REALMS = "/admin/realms/";

    private CliUtils() {
    }

    /**
     * {@code kcadm.sh} equivalente a uma chamada à Admin API. O kcadm é só um cliente da mesma API:
     * get = GET, create = POST, update = PUT, delete = DELETE; {@code -r} escolhe o realm alvo.
     */
    public static String kcadm(String metodo, String caminho, JsonNode corpo) {
        String semConsulta = caminho.contains("?") ? caminho.substring(0, caminho.indexOf('?')) : caminho;
        String consulta = caminho.contains("?") ? caminho.substring(caminho.indexOf('?') + 1) : "";
        String recurso;
        String realm = null;
        if (semConsulta.startsWith(PREFIXO_ADMIN_REALMS)) {
            String resto = semConsulta.substring(PREFIXO_ADMIN_REALMS.length());
            int barra = resto.indexOf('/');
            if (barra < 0) {
                recurso = "realms/" + resto;
            } else {
                realm = resto.substring(0, barra);
                recurso = resto.substring(barra + 1);
            }
        } else if (semConsulta.equals("/admin/realms")) {
            recurso = "realms";
        } else {
            recurso = semConsulta.replaceFirst("^/admin/", "");
        }
        StringBuilder linha = new StringBuilder(Lab.KCADM).append(' ').append(verbo(metodo)).append(' ').append(recurso);
        if (realm != null) {
            linha.append(" -r ").append(realm);
        }
        for (String par : consulta.isEmpty() ? new String[0] : consulta.split("&")) {
            linha.append(" -q ").append(delimitar(decodificar(par)));
        }
        if (corpo != null && !corpo.isMissingNode() && !corpo.isNull()) {
            linha.append(" -b ").append(delimitar(MascaraUtils.mascarar(corpo).toString()));
        } else if ("PUT".equals(metodo)) {
            // PUT sem corpo (ex.: entrar num grupo): -n evita que o kcadm leia o recurso antes
            linha.append(" -n -b '{}'");
        }
        return linha.toString();
    }

    /** "curl -s -X POST <url> -d chave=valor ..." para um corpo de formulário (mascarado). */
    public static String curlFormulario(String url, Map<String, String> formulario, List<String> cabecalhos) {
        StringBuilder linha = new StringBuilder("curl -s -X POST ").append(url);
        cabecalhos.forEach(cabecalho -> linha.append(" -H ").append(delimitarDuplo(cabecalho)));
        formulario.forEach((chave, valor) -> linha.append(" -d ")
                .append(delimitar(chave + "=" + MascaraUtils.mascararSeSensivel(chave, valor))));
        return linha.toString();
    }

    /** "curl -s [-X METODO] [-H ...] [-d 'json'] <url>" para chamadas com corpo JSON ou sem corpo. */
    public static String curl(String metodo, String url, List<String> cabecalhos, JsonNode corpoJson) {
        StringBuilder linha = new StringBuilder("curl -s");
        if (!"GET".equals(metodo)) {
            linha.append(" -X ").append(metodo);
        }
        cabecalhos.forEach(cabecalho -> linha.append(" -H ").append(delimitarDuplo(cabecalho)));
        if (corpoJson != null && !corpoJson.isMissingNode()) {
            linha.append(" -H \"Content-Type: application/json\" -d ")
                    .append(delimitar(MascaraUtils.mascarar(corpoJson).toString()));
        }
        linha.append(' ').append(MascaraUtils.mascararUrl(url));
        return linha.toString();
    }

    /** Cabeçalho "Authorization: Bearer eyJh••••" para a linha de curl. */
    public static List<String> bearer(String token) {
        List<String> cabecalhos = new ArrayList<>();
        if (token != null && !token.isBlank()) {
            cabecalhos.add("Authorization: Bearer " + MascaraUtils.mascarar(token));
        }
        return cabecalhos;
    }

    private static String verbo(String metodo) {
        return switch (metodo) {
            case "POST" -> "create";
            case "PUT" -> "update";
            case "DELETE" -> "delete";
            default -> "get";
        };
    }

    /** Valor como argumento de shell: aspas simples quando há espaço, aspas, $, {, }, ; ou \. */
    public static String delimitar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "''";
        }
        String unicaLinha = valor.replace("\n", "\\n");
        boolean precisa = unicaLinha.chars().anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '\''
                || c == '$' || c == '{' || c == '}' || c == ';' || c == '\\' || c == '&' || c == '|'
                || c == '<' || c == '>' || c == '(' || c == ')' || c == '*' || c == '?' || c == '[' || c == ']');
        if (!precisa) {
            return unicaLinha;
        }
        return "'" + unicaLinha.replace("'", "'\\''") + "'";
    }

    /** Valor entre aspas duplas (cabeçalhos HTTP: "Authorization: Bearer ..."). */
    public static String delimitarDuplo(String valor) {
        return "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\"";
    }

    private static String decodificar(String valor) {
        try {
            return URLDecoder.decode(valor, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return valor;
        }
    }
}
