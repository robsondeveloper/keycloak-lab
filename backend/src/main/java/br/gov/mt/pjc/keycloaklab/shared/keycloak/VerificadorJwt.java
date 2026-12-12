package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;

import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

/**
 * Confere a assinatura de um JWT do realm com a chave pública publicada na JWKS
 * ({@code GET /realms/lab/protocol/openid-connect/certs}): acha a chave pelo {@code kid} do cabeçalho e
 * verifica com a API de criptografia do JDK. É o que qualquer API faz "offline", sem perguntar ao
 * Keycloak se o token é válido.
 */
@ApplicationScoped
public class VerificadorJwt {

    @Inject
    KeycloakClient keycloak;

    /** Resultado da verificação: a chave usada (JWK) e o motivo, em português. */
    public record Verificacao(boolean valida, String motivo, String kid, String algoritmo, JsonNode chave) {
    }

    /** Busca a JWKS (chamada registrada no terminal) e verifica. */
    public Verificacao verificar(String token) {
        JsonNode jwks = keycloak.exigir(RequisicaoKeycloak.get(Lab.CERTS)
                .identidade("sem autenticação (JWKS é pública)")).getCorpo();
        return verificar(token, jwks);
    }

    public Verificacao verificar(String token, JsonNode jwks) {
        JwtUtils.Partes partes = JwtUtils.partes(token);
        String algoritmo = partes.cabecalho().path("alg").asString(null);
        String kid = partes.cabecalho().path("kid").asString(null);
        if (partes.cabecalho().isMissingNode() || algoritmo == null) {
            return new Verificacao(false, "O cabeçalho não é um JSON válido com \"alg\"", kid, algoritmo, MissingNode.getInstance());
        }
        JsonNode chave = MissingNode.getInstance();
        for (JsonNode jwk : jwks.path("keys").values()) {
            if (kid != null && kid.equals(jwk.path("kid").asString(null))) {
                chave = jwk;
                break;
            }
        }
        if (chave.isMissingNode()) {
            return new Verificacao(false, "Nenhuma chave com kid " + kid + " na JWKS do realm (token de outro realm, "
                    + "ou o realm foi recriado e as chaves mudaram)", kid, algoritmo, chave);
        }
        if (algoritmo.startsWith("HS")) {
            return new Verificacao(false, "Algoritmo simétrico " + algoritmo + ": a chave é secreta e não está na JWKS",
                    kid, algoritmo, chave);
        }
        try {
            Signature assinatura = assinatura(algoritmo);
            assinatura.initVerify(chavePublica(chave));
            assinatura.update(partes.conteudoAssinado());
            byte[] bytes = partes.assinatura();
            boolean ok = assinatura.verify(algoritmo.startsWith("ES") ? derDeEcdsa(bytes) : bytes);
            String motivo = ok
                    ? "Assinatura " + algoritmo + " conferida com a chave " + kid + " da JWKS"
                    : "Assinatura " + algoritmo + " NÃO confere: o cabeçalho ou o payload foram alterados depois da emissão";
            return new Verificacao(ok, motivo, kid, algoritmo, chave);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return new Verificacao(false, "Não foi possível verificar: " + e.getMessage(), kid, algoritmo, chave);
        }
    }

    private static Signature assinatura(String algoritmo) throws GeneralSecurityException {
        return switch (algoritmo) {
            case "RS256" -> Signature.getInstance("SHA256withRSA");
            case "RS384" -> Signature.getInstance("SHA384withRSA");
            case "RS512" -> Signature.getInstance("SHA512withRSA");
            case "PS256" -> pss("SHA-256", MGF1ParameterSpec.SHA256, 32);
            case "PS384" -> pss("SHA-384", MGF1ParameterSpec.SHA384, 48);
            case "PS512" -> pss("SHA-512", MGF1ParameterSpec.SHA512, 64);
            case "ES256" -> Signature.getInstance("SHA256withECDSA");
            case "ES384" -> Signature.getInstance("SHA384withECDSA");
            case "ES512" -> Signature.getInstance("SHA512withECDSA");
            default -> throw new GeneralSecurityException("algoritmo " + algoritmo + " não suportado pelo lab");
        };
    }

    private static Signature pss(String hash, MGF1ParameterSpec mgf, int sal) throws GeneralSecurityException {
        Signature assinatura = Signature.getInstance("RSASSA-PSS");
        assinatura.setParameter(new PSSParameterSpec(hash, "MGF1", mgf, sal, 1));
        return assinatura;
    }

    private static PublicKey chavePublica(JsonNode jwk) throws GeneralSecurityException {
        String tipo = jwk.path("kty").asString("");
        if ("RSA".equals(tipo)) {
            return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(
                    inteiro(jwk.path("n").asString()), inteiro(jwk.path("e").asString())));
        }
        if ("EC".equals(tipo)) {
            String curva = switch (jwk.path("crv").asString("")) {
                case "P-384" -> "secp384r1";
                case "P-521" -> "secp521r1";
                default -> "secp256r1";
            };
            AlgorithmParameters parametros = AlgorithmParameters.getInstance("EC");
            parametros.init(new ECGenParameterSpec(curva));
            ECParameterSpec spec = parametros.getParameterSpec(ECParameterSpec.class);
            ECPoint ponto = new ECPoint(inteiro(jwk.path("x").asString()), inteiro(jwk.path("y").asString()));
            return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(ponto, spec));
        }
        throw new GeneralSecurityException("tipo de chave " + tipo + " não suportado");
    }

    private static BigInteger inteiro(String base64url) {
        return new BigInteger(1, Base64.getUrlDecoder().decode(base64url));
    }

    /** JWS usa ECDSA no formato R||S; a API do JDK espera DER (SEQUENCE de dois INTEGER). */
    private static byte[] derDeEcdsa(byte[] rs) {
        int metade = rs.length / 2;
        byte[] r = inteiroDer(java.util.Arrays.copyOfRange(rs, 0, metade));
        byte[] s = inteiroDer(java.util.Arrays.copyOfRange(rs, metade, rs.length));
        int tamanho = r.length + s.length;
        java.io.ByteArrayOutputStream saida = new java.io.ByteArrayOutputStream();
        saida.write(0x30);
        if (tamanho > 127) {
            saida.write(0x81);
        }
        saida.write(tamanho);
        saida.writeBytes(r);
        saida.writeBytes(s);
        return saida.toByteArray();
    }

    private static byte[] inteiroDer(byte[] valor) {
        byte[] positivo = new BigInteger(1, valor).toByteArray();
        byte[] saida = new byte[positivo.length + 2];
        saida[0] = 0x02;
        saida[1] = (byte) positivo.length;
        System.arraycopy(positivo, 0, saida, 2, positivo.length);
        return saida;
    }
}
