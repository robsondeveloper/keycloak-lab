package br.gov.mt.pjc.keycloaklab.core.exceptions;

import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.http.DependenciaIndisponivelException;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakException;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.ldap.LdapClient;
import br.gov.mt.pjc.keycloaklab.shared.lldap.LldapClient;
import io.quarkus.arc.Arc;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.List;

/**
 * Converte exceções num corpo JSON simples: {@code {"status", "mensagem", "chamadas"}}. As chamadas
 * feitas até o erro vão junto, para o terminal mostrar exatamente onde o Keycloak recusou.
 *
 * <p>Erros de Bean Validation continuam com o formato padrão do Quarkus (status 400 + violations).
 */
public class ManipuladorExcecoes {

    private static final Logger LOG = Logger.getLogger(ManipuladorExcecoes.class);

    @Inject
    RegistroChamadas registro;

    @ServerExceptionMapper
    public Response mapear(WebApplicationException excecao) {
        return responder(excecao.getResponse().getStatus(), excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(KeycloakException excecao) {
        String caminho = excecao.getCaminho() == null ? "" : excecao.getCaminho().replaceFirst("\\?.*", "");
        return switch (excecao.getStatus()) {
            case 401 -> responder(401, "O Keycloak recusou a autenticação em " + caminho + ": " + excecao.getMessage());
            case 403 -> responder(403, "O Keycloak negou o acesso a " + caminho + ": " + excecao.getMessage());
            case 404 -> responder(404, "Não encontrado no Keycloak: " + caminho
                    + (excecao.getMessage().startsWith("HTTP") ? "" : " — " + excecao.getMessage())
                    + (caminho.startsWith("/admin/realms/lab") || caminho.startsWith("/realms/lab")
                    ? ". O realm lab existe? Use Preparar na tela Início." : ""));
            case 400, 405, 409, 412, 415, 429 -> responder(excecao.getStatus(), "O Keycloak recusou: " + excecao.getMessage());
            default -> {
                LOG.errorf("Keycloak respondeu %d em %s: %s", excecao.getStatus(), caminho, excecao.getMessage());
                yield responder(502, "O Keycloak respondeu com erro " + excecao.getStatus() + ": " + excecao.getMessage());
            }
        };
    }

    @ServerExceptionMapper
    public Response mapear(DependenciaIndisponivelException excecao) {
        LOG.warn(excecao.getMessage());
        return responder(excecao.isTimeout() ? 504 : 503, excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(LdapClient.LdapException excecao) {
        int status = excecao.getCodigo() != null && excecao.getCodigo() == 49 ? 401 : 400;
        return responder(status, excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(LldapClient.LldapException excecao) {
        return responder(400, "O LLDAP recusou: " + excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(IllegalArgumentException excecao) {
        return responder(400, excecao.getMessage());
    }

    private Response responder(int status, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErroDto(status, mensagem, chamadas()))
                .build();
    }

    private List<ChamadaDto> chamadas() {
        return Arc.container().requestContext().isActive() ? registro.chamadas() : List.of();
    }
}
