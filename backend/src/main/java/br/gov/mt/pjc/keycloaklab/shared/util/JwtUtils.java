package br.gov.mt.pjc.keycloaklab.shared.util;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Decodifica um JWT compacto ({@code cabecalho.payload.assinatura}, cada parte em base64url).
 * Decodificar NÃO é validar: qualquer um lê o payload. A validação (assinatura pela JWKS) fica no
 * {@code VerificadorJwt}.
 */
public final class JwtUtils {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private JwtUtils() {
    }

    public record Partes(String cabecalhoB64, String payloadB64, String assinaturaB64, JsonNode cabecalho, JsonNode payload) {
        /** Bytes que a assinatura cobre: "cabecalho.payload" em ASCII. */
        public byte[] conteudoAssinado() {
            return (cabecalhoB64 + "." + payloadB64).getBytes(StandardCharsets.US_ASCII);
        }

        public byte[] assinatura() {
            return Base64.getUrlDecoder().decode(assinaturaB64);
        }
    }

    /** Separa e decodifica as partes; partes que não são JSON viram MissingNode. */
    public static Partes partes(String token) {
        String[] pedacos = token.trim().split("\\.", -1);
        if (pedacos.length != 3) {
            throw new IllegalArgumentException("Um JWT tem três partes separadas por ponto; este tem " + pedacos.length);
        }
        return new Partes(pedacos[0], pedacos[1], pedacos[2], json(pedacos[0]), json(pedacos[1]));
    }

    /** Payload decodificado, ou MissingNode quando o texto não é um JWT. */
    public static JsonNode payload(String token) {
        if (token == null || token.isBlank()) {
            return MissingNode.getInstance();
        }
        try {
            return partes(token).payload();
        } catch (IllegalArgumentException e) {
            return MissingNode.getInstance();
        }
    }

    /** Claim "aud" como lista (o padrão permite texto ou array). */
    public static List<String> audiencia(JsonNode payload) {
        List<String> lista = new ArrayList<>();
        JsonNode aud = payload.path("aud");
        if (aud.isString()) {
            lista.add(aud.asString());
        } else if (aud.isArray()) {
            aud.values().forEach(item -> lista.add(item.asString()));
        }
        return lista;
    }

    /** realm_access.roles */
    public static List<String> papeisRealm(JsonNode payload) {
        return JsonUtils.textos(payload.path("realm_access"), "roles");
    }

    /** resource_access.{client}.roles */
    public static List<String> papeisCliente(JsonNode payload, String clientId) {
        return JsonUtils.textos(payload.path("resource_access").path(clientId), "roles");
    }

    private static JsonNode json(String base64url) {
        try {
            byte[] bytes = Base64.getUrlDecoder().decode(base64url);
            return JSON.readTree(new String(bytes, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException | JacksonException e) {
            return MissingNode.getInstance();
        }
    }
}
