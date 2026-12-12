package br.gov.mt.pjc.keycloaklab.shared.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * PKCE (RFC 7636): o client gera um segredo aleatório (code_verifier), manda só o hash
 * (code_challenge = BASE64URL(SHA-256(verifier))) na URL de autorização e revela o verifier na troca
 * do code. Quem intercepta o code no redirecionamento não tem o verifier.
 */
public final class PkceUtils {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final Base64.Encoder BASE64URL = Base64.getUrlEncoder().withoutPadding();

    private PkceUtils() {
    }

    /** 32 bytes aleatórios em base64url = 43 caracteres (o mínimo da RFC é 43, o máximo 128). */
    public static String gerarVerifier() {
        return aleatorio(32);
    }

    /** code_challenge do método S256. */
    public static String desafioS256(String verifier) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return BASE64URL.encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }

    /** Valor aleatório em base64url (state, nonce, identificadores). */
    public static String aleatorio(int bytes) {
        byte[] dados = new byte[bytes];
        ALEATORIO.nextBytes(dados);
        return BASE64URL.encodeToString(dados);
    }
}
