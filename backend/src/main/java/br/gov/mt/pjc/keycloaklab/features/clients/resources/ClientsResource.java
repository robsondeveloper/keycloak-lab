package br.gov.mt.pjc.keycloaklab.features.clients.resources;

import br.gov.mt.pjc.keycloaklab.features.clients.dtos.ClienteDto;
import br.gov.mt.pjc.keycloaklab.features.clients.dtos.RedirectUrisDto;
import br.gov.mt.pjc.keycloaklab.features.clients.dtos.SegredoDto;
import br.gov.mt.pjc.keycloaklab.features.clients.services.ClientsService;
import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/clients")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Clients", description = "Os cinco clients do realm lab: tipos, fluxos, redirect URIs e segredos")
public class ClientsResource {

    @Inject
    ClientsService service;

    @GET
    @Operation(summary = "Listar os clients lab-*")
    public ResultadoDto<List<ClienteDto>> listar() {
        return service.listar();
    }

    @GET
    @Path("/{clientId}")
    @Operation(summary = "Detalhar um client (com escopos padrão e opcionais)")
    public ResultadoDto<ClienteDto> buscar(@PathParam("clientId") @Pattern(regexp = Padroes.CLIENT_LAB,
            message = Padroes.MENSAGEM_CLIENT_LAB) String clientId) {
        return service.buscar(clientId);
    }

    @PUT
    @Path("/{clientId}/redirect-uris")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Trocar os redirect URIs válidos")
    public ResultadoDto<ClienteDto> redirectUris(@PathParam("clientId") @Pattern(regexp = Padroes.CLIENT_LAB,
            message = Padroes.MENSAGEM_CLIENT_LAB) String clientId, @Valid @NotNull RedirectUrisDto corpo) {
        return service.redirectUris(clientId, corpo.getRedirectUris());
    }

    @GET
    @Path("/{clientId}/segredo")
    @Operation(summary = "Ler o segredo de um client confidencial")
    public ResultadoDto<SegredoDto> segredo(@PathParam("clientId") @Pattern(regexp = Padroes.CLIENT_LAB,
            message = Padroes.MENSAGEM_CLIENT_LAB) String clientId) {
        return service.segredo(clientId);
    }

    @POST
    @Path("/{clientId}/segredo")
    @Operation(summary = "Rotacionar o segredo (gera um novo)")
    public ResultadoDto<SegredoDto> rotacionar(@PathParam("clientId") @Pattern(regexp = Padroes.CLIENT_LAB,
            message = Padroes.MENSAGEM_CLIENT_LAB) String clientId) {
        return service.rotacionar(clientId);
    }

    @POST
    @Path("/{clientId}/segredo/restaurar")
    @Operation(summary = "Voltar ao segredo fixo do lab")
    public ResultadoDto<SegredoDto> restaurar(@PathParam("clientId") @Pattern(regexp = Padroes.CLIENT_LAB,
            message = Padroes.MENSAGEM_CLIENT_LAB) String clientId) {
        return service.restaurar(clientId);
    }
}
