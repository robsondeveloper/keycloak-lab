package br.gov.mt.pjc.keycloaklab.features.fluxos.resources;

import br.gov.mt.pjc.keycloaklab.features.eventos.services.BackchannelService;
import br.gov.mt.pjc.keycloaklab.features.fluxos.dtos.IniciarFluxoDto;
import br.gov.mt.pjc.keycloaklab.features.fluxos.dtos.InicioFluxoDto;
import br.gov.mt.pjc.keycloaklab.features.fluxos.dtos.ResultadoFluxoDto;
import br.gov.mt.pjc.keycloaklab.features.fluxos.services.FluxosService;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.util.MascaraUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.net.URI;

@Path("/fluxos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Fluxos", description = "Authorization Code + PKCE, callback, troca do code e backchannel logout")
public class FluxosResource {

    @Inject
    FluxosService service;

    @Inject
    BackchannelService backchannel;

    @POST
    @Path("/codigo/iniciar")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Gerar verifier, challenge, state e nonce e montar a URL de autorização")
    public ResultadoDto<InicioFluxoDto> iniciar(@Valid @NotNull IniciarFluxoDto pedido,
                                                @HeaderParam("Origin") String origem,
                                                @HeaderParam("Referer") String referer) {
        return service.iniciar(pedido, origem != null ? origem : referer);
    }

    @GET
    @Path("/callback")
    @Produces({MediaType.APPLICATION_JSON, MediaType.TEXT_HTML, MediaType.WILDCARD})
    @Operation(summary = "Destino do Keycloak depois do login (redirect_uri): troca o code e redireciona ao frontend")
    public Response callback(@QueryParam("code") @Size(max = 4000) String code,
                             @QueryParam("state") @Size(max = 200) String state,
                             @QueryParam("iss") @Size(max = 300) String iss,
                             @QueryParam("error") @Size(max = 200) String erro,
                             @QueryParam("error_description") @Size(max = 1000) String descricaoErro,
                             @HeaderParam(HttpHeaders.ACCEPT) String accept) {
        boolean navegador = accept != null && accept.contains("text/html");
        String destino = service.callback(code, state, iss, erro, descricaoErro, navegador);
        return Response.status(Response.Status.FOUND).location(URI.create(destino)).build();
    }

    @GET
    @Path("/codigo/{state}")
    @Operation(summary = "Resultado do fluxo; as chamadas são a linha do tempo guardada")
    public ResultadoDto<ResultadoFluxoDto> consultar(@PathParam("state") @Size(max = 200) String state) {
        return service.consultar(state);
    }

    @POST
    @Path("/codigo/{state}/repetir")
    @Operation(summary = "Enviar o mesmo code de novo (o Keycloak recusa: uso único)")
    public ResultadoDto<ResultadoFluxoDto> repetir(@PathParam("state") @Size(max = 200) String state) {
        return service.repetir(state);
    }

    @POST
    @Path("/backchannel-logout")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Operation(summary = "Chamado PELO KEYCLOAK quando uma sessão do lab-bff termina (OIDC Back-Channel Logout)")
    public Response backchannelLogout(@FormParam("logout_token") @Size(max = 8000) String logoutToken) {
        long inicio = System.nanoTime();
        if (logoutToken == null || logoutToken.isBlank() || !MascaraUtils.pareceJwt(logoutToken)) {
            throw new BadRequestException("invalid_request: logout_token ausente ou malformado");
        }
        backchannel.receber(logoutToken, RegistroChamadas.duracaoMs(inicio));
        return Response.ok().header("Cache-Control", "no-store").build();
    }
}
