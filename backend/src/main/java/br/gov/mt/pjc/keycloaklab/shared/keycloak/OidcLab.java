package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Pedidos aos endpoints de protocolo OIDC em nome de um client do lab. Clients confidenciais mandam o
 * {@code client_secret} no corpo (client_secret_post); clients públicos só o {@code client_id}.
 */
@ApplicationScoped
public class OidcLab {

    @ConfigProperty(name = "lab.bff.client-secret")
    String segredoBff;

    @ConfigProperty(name = "lab.servico.client-secret")
    String segredoServico;

    @ConfigProperty(name = "lab.api.client-secret")
    String segredoApi;

    /**
     * POST num endpoint de protocolo, já autenticado como o client. {@code campos} são pares nome/valor do
     * formulário (vêm antes de client_id e client_secret, na ordem dada).
     */
    public RequisicaoKeycloak post(String endpoint, String clientId, String... campos) {
        RequisicaoKeycloak requisicao = RequisicaoKeycloak.post(endpoint).semToken().identidade("client " + clientId);
        for (int i = 0; i + 1 < campos.length; i += 2) {
            if (campos[i + 1] != null) {
                requisicao.formulario(campos[i], campos[i + 1]);
            }
        }
        requisicao.formulario("client_id", clientId);
        String segredo = segredo(clientId);
        if (segredo != null) {
            requisicao.formulario("client_secret", segredo);
        }
        return requisicao;
    }

    /** POST no token endpoint como o client. */
    public RequisicaoKeycloak token(String clientId, String... campos) {
        return post(Lab.TOKEN, clientId, campos);
    }

    public String segredo(String clientId) {
        return switch (clientId) {
            case Lab.CLIENT_BFF -> segredoBff;
            case Lab.CLIENT_SERVICO -> segredoServico;
            case Lab.CLIENT_API -> segredoApi;
            default -> null;
        };
    }

    public static boolean confidencial(String clientId) {
        return Lab.CLIENT_BFF.equals(clientId) || Lab.CLIENT_SERVICO.equals(clientId) || Lab.CLIENT_API.equals(clientId);
    }
}
