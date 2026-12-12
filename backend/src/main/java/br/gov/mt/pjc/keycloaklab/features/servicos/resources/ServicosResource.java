package br.gov.mt.pjc.keycloaklab.features.servicos.resources;

import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.AudienciaDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.ChamadaApiDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.ChamarApiDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.LigarDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.TokenServicoDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.TokenTrocadoDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.dtos.TrocaDto;
import br.gov.mt.pjc.keycloaklab.features.servicos.services.ServicosService;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/servicos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Serviços", description = "Client credentials, audiência, chamada à API protegida e token exchange")
public class ServicosResource {

    @Inject
    ServicosService service;

    @POST
    @Path("/token")
    @Operation(summary = "Token do lab-servico (grant_type=client_credentials)")
    public ResultadoDto<TokenServicoDto> token() {
        return service.token();
    }

    @POST
    @Path("/chamar")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Chamar a API protegida com um token (ou sem)")
    public ResultadoDto<ChamadaApiDto> chamar(@Valid @NotNull ChamarApiDto corpo) {
        return service.chamar(corpo.getMetodo(), corpo.getRecurso(), corpo.getToken());
    }

    @GET
    @Path("/audiencia")
    @Operation(summary = "O audience mapper do scope lab-api-audience está ligado?")
    public ResultadoDto<AudienciaDto> audiencia() {
        return service.audiencia();
    }

    @PUT
    @Path("/audiencia")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Remover ou recriar o audience mapper")
    public ResultadoDto<AudienciaDto> audiencia(@Valid @NotNull LigarDto corpo) {
        return service.audiencia(corpo.getLigada());
    }

    @POST
    @Path("/troca")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Standard Token Exchange pedido pelo lab-bff")
    public ResultadoDto<TokenTrocadoDto> trocar(@Valid @NotNull TrocaDto corpo) {
        return service.trocar(corpo.getSubjectToken(), corpo.getAudiencia());
    }
}
