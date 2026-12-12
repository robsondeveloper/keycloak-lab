package br.gov.mt.pjc.keycloaklab.features.console.resources;

import br.gov.mt.pjc.keycloaklab.features.console.dtos.ConsoleDto;
import br.gov.mt.pjc.keycloaklab.features.console.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.keycloaklab.features.console.services.ConsoleService;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/console")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Console", description = "Qualquer chamada à Admin REST API ou aos endpoints de protocolo")
public class ConsoleResource {

    @Inject
    ConsoleService service;

    @POST
    @Operation(summary = "Executar uma chamada (erros do Keycloak voltam em dados)")
    public ResultadoDto<ConsoleDto> executar(@Valid @NotNull ConsoleRequestDto pedido) {
        return service.executar(pedido);
    }
}
