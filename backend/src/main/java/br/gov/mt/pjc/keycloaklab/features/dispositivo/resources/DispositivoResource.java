package br.gov.mt.pjc.keycloaklab.features.dispositivo.resources;

import br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos.ConsultaDispositivoDto;
import br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos.IniciarDispositivoDto;
import br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos.InicioDispositivoDto;
import br.gov.mt.pjc.keycloaklab.features.dispositivo.services.DispositivoService;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/dispositivo")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Dispositivo", description = "Device Authorization Grant (RFC 8628) com o client lab-dispositivo")
public class DispositivoResource {

    @Inject
    DispositivoService service;

    @POST
    @Path("/iniciar")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Pedir device_code e user_code")
    public ResultadoDto<InicioDispositivoDto> iniciar(@Valid IniciarDispositivoDto corpo) {
        return service.iniciar(corpo == null ? null : corpo.getEscopo());
    }

    @POST
    @Path("/{id}/consultar")
    @Operation(summary = "Consultar o token endpoint uma vez (polling)")
    public ResultadoDto<ConsultaDispositivoDto> consultar(@PathParam("id") @Pattern(regexp = "^[A-Za-z0-9_-]{8,40}$",
            message = "Identificador inválido") String id) {
        return service.consultar(id);
    }
}
