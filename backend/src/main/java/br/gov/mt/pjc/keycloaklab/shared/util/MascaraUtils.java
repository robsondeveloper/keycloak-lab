package br.gov.mt.pjc.keycloaklab.shared.util;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Esconde segredos antes de mostrá-los no terminal: tokens (JWT e opacos), segredos de client, codes,
 * code_verifier, device_code, senhas e cookies de sessão. Boa prática que vale para qualquer log.
 *
 * <p>Regra: os 4 primeiros caracteres + {@code ••••}; valores com menos de 8 caracteres viram só
 * {@code ••••}. Corpo e resposta são truncados em {@value #LIMITE_TEXTO} caracteres.
 */
public final class MascaraUtils {

    public static final int LIMITE_TEXTO = 4000;
    private static final int VISIVEIS = 4;
    private static final String PONTOS = "••••";

    /** Nomes de campos (JSON, formulário ou query string) cujo valor é sempre escondido. */
    private static final Set<String> CAMPOS_SENSIVEIS = Set.of(
            "access_token", "id_token", "refresh_token", "subject_token", "logout_token", "id_token_hint",
            "client_secret", "secret", "code", "code_verifier", "device_code", "password", "senha", "novasenha",
            "token", "refreshtoken", "accesstoken", "idtoken", "bindcredential", "credential", "key_seed",
            "jwt_secret", "codeverifier", "devicecode", "segredo");

    /** Tipos de credencial cujo campo {@code value} é segredo ({"type": "password", "value": "..."}). */
    private static final Set<String> TIPOS_COM_VALOR_SECRETO = Set.of("password", "secret");

    /** JWT compacto (JWS): cabeçalho e payload JSON em base64url começam com "eyJ". */
    private static final Pattern FORMATO_JWT = Pattern.compile("^eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*$");
    private static final Pattern JWT_NO_TEXTO = Pattern.compile("eyJ[A-Za-z0-9_-]{4,}\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*");

    private MascaraUtils() {
    }

    /** "eyJhbGciOiJSUzI1NiJ9..." → "eyJh••••"; valores curtos (menos de 8 caracteres) → "••••". */
    public static String mascarar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return valor;
        }
        if (valor.length() < VISIVEIS * 2) {
            return PONTOS;
        }
        return valor.substring(0, VISIVEIS) + PONTOS;
    }

    public static boolean sensivel(String chave) {
        return chave != null && CAMPOS_SENSIVEIS.contains(chave.toLowerCase(Locale.ROOT));
    }

    public static boolean pareceJwt(String valor) {
        return valor != null && FORMATO_JWT.matcher(valor).matches();
    }

    /** Valor mascarado quando a chave é sensível ou o valor tem formato de JWT. */
    public static String mascararSeSensivel(String chave, String valor) {
        if (sensivel(chave) || pareceJwt(valor)) {
            return mascarar(valor);
        }
        return valor;
    }

    /** Troca qualquer JWT dentro de um texto livre ("Bearer eyJ...") pela versão mascarada. */
    public static String mascararJwtsNoTexto(String texto) {
        if (texto == null) {
            return null;
        }
        Matcher m = JWT_NO_TEXTO.matcher(texto);
        StringBuilder saida = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(saida, Matcher.quoteReplacement(mascarar(m.group())));
        }
        m.appendTail(saida);
        return saida.toString();
    }

    /** Cópia do JSON com os campos sensíveis mascarados (o original não é alterado). */
    public static JsonNode mascarar(JsonNode no) {
        JsonNode copia = no.deepCopy();
        mascararNo(copia);
        return copia;
    }

    private static void mascararNo(JsonNode no) {
        if (no instanceof ObjectNode objeto) {
            boolean valorSecreto = objeto.path("type").isString()
                    && TIPOS_COM_VALOR_SECRETO.contains(objeto.path("type").asString().toLowerCase(Locale.ROOT));
            List<String> nomes = new ArrayList<>(objeto.propertyNames());
            for (String nome : nomes) {
                JsonNode valor = objeto.get(nome);
                if (sensivel(nome) || (valorSecreto && "value".equals(nome))) {
                    mascararCampo(objeto, nome, valor);
                } else if (valor.isString() && pareceJwt(valor.asString())) {
                    objeto.put(nome, mascarar(valor.asString()));
                } else {
                    mascararNo(valor);
                }
            }
        } else if (no instanceof ArrayNode lista) {
            for (int i = 0; i < lista.size(); i++) {
                JsonNode item = lista.get(i);
                if (item.isString() && pareceJwt(item.asString())) {
                    lista.set(i, lista.stringNode(mascarar(item.asString())));
                } else {
                    mascararNo(item);
                }
            }
        }
    }

    private static void mascararCampo(ObjectNode objeto, String nome, JsonNode valor) {
        if (valor.isString()) {
            objeto.put(nome, mascarar(valor.asString()));
        } else if (valor instanceof ArrayNode lista) {
            ArrayNode mascarada = objeto.arrayNode();
            for (JsonNode item : lista.values()) {
                mascarada.add(item.isString() ? mascarar(item.asString()) : PONTOS);
            }
            objeto.set(nome, mascarada);
        } else if (!valor.isNull() && !valor.isMissingNode()) {
            objeto.put(nome, PONTOS);
        }
    }

    /**
     * Corpo {@code application/x-www-form-urlencoded} para leitura humana: valores decodificados e os
     * sensíveis mascarados ("grant_type=client_credentials&client_secret=lab-••••").
     */
    public static String mascararFormulario(String formulario) {
        if (formulario == null || formulario.isEmpty()) {
            return formulario;
        }
        List<String> partes = new ArrayList<>();
        for (String par : formulario.split("&")) {
            int igual = par.indexOf('=');
            String chave = decodificar(igual < 0 ? par : par.substring(0, igual));
            String valor = igual < 0 ? "" : decodificar(par.substring(igual + 1));
            partes.add(chave + "=" + mascararSeSensivel(chave, valor));
        }
        return String.join("&", partes);
    }

    /** Caminho com query string ("/callback?code=abc&state=x"), com os parâmetros sensíveis mascarados. */
    public static String mascararUrl(String url) {
        if (url == null) {
            return null;
        }
        int interrogacao = url.indexOf('?');
        if (interrogacao < 0) {
            return url;
        }
        StringBuilder saida = new StringBuilder(url.substring(0, interrogacao + 1));
        String[] pares = url.substring(interrogacao + 1).split("&");
        for (int i = 0; i < pares.length; i++) {
            String par = pares[i];
            int igual = par.indexOf('=');
            if (igual > 0 && (sensivel(decodificar(par.substring(0, igual)))
                    || pareceJwt(decodificar(par.substring(igual + 1))))) {
                par = par.substring(0, igual + 1) + mascarar(decodificar(par.substring(igual + 1)));
            }
            saida.append(i == 0 ? "" : "&").append(par);
        }
        return saida.toString();
    }

    /** Cabeçalho para exibição: Authorization, Cookie e Set-Cookie com KEYCLOAK_* mascarados. */
    public static String mascararCabecalho(String nome, String valor) {
        String minusculo = nome.toLowerCase(Locale.ROOT);
        if (minusculo.equals("authorization")) {
            int espaco = valor.indexOf(' ');
            return espaco < 0 ? mascarar(valor) : valor.substring(0, espaco + 1) + mascarar(valor.substring(espaco + 1));
        }
        if (minusculo.equals("cookie") || minusculo.equals("set-cookie")) {
            return valor.replaceAll("(KEYCLOAK_[A-Z_]+|AUTH_SESSION_ID[A-Z_]*)=([^;]{0,4})[^;]*", "$1=$2" + PONTOS);
        }
        return mascararJwtsNoTexto(valor);
    }

    /** Trunca em {@value #LIMITE_TEXTO} caracteres, com o sufixo "… (+N caracteres)". */
    public static String truncar(String texto) {
        if (texto == null || texto.length() <= LIMITE_TEXTO) {
            return texto;
        }
        return texto.substring(0, LIMITE_TEXTO) + "… (+" + (texto.length() - LIMITE_TEXTO) + " caracteres)";
    }

    private static String decodificar(String valor) {
        try {
            return URLDecoder.decode(valor, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return valor;
        }
    }
}
