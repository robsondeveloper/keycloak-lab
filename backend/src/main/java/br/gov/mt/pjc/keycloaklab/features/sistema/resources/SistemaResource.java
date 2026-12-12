package br.gov.mt.pjc.keycloaklab.features.sistema.resources;

import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.CredenciaisDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.SaudeDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.StatusDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.services.SistemaService;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/sistema")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Sistema", description = "Estado do Keycloak, preparação do realm lab e credenciais de estudo")
public class SistemaResource {

    @Inject
    SistemaService service;

    @GET
    @Path("/saude")
    @Operation(summary = "Estado resumido (GET /realms/lab); nunca falha")
    public ResultadoDto<SaudeDto> saude() {
        return service.saude();
    }

    @GET
    @Path("/status")
    @Operation(summary = "Versão, discovery document, resumo do realm, contagens e dependências")
    public ResultadoDto<StatusDto> status() {
        return service.status();
    }

    @POST
    @Path("/preparar")
    @Operation(summary = "Criar (de forma idempotente) tudo o que o laboratório usa")
    public ResultadoDto<PreparacaoDto> preparar() {
        return service.preparar();
    }

    @POST
    @Path("/recriar")
    @Operation(summary = "Apagar o realm lab, os usuários do LLDAP e os e-mails, e preparar de novo")
    public ResultadoDto<PreparacaoDto> recriar() {
        return service.recriar();
    }

    @GET
    @Path("/credenciais")
    @Operation(summary = "Endereços, usuários, segredos e comandos de CLI (APENAS PARA ESTUDO)")
    public ResultadoDto<CredenciaisDto> credenciais() {
        return service.credenciais();
    }
}
