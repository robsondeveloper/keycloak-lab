package br.gov.mt.pjc.keycloaklab.features.eventos.resources;

import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.EventoAdminDto;
import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.EventoLoginDto;
import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.LogoutRecebidoDto;
import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.SessaoDto;
import br.gov.mt.pjc.keycloaklab.features.eventos.services.BackchannelService;
import br.gov.mt.pjc.keycloaklab.features.eventos.services.EventosService;
import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestStreamElementType;

import java.util.List;

@Path("/eventos")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Sessões e eventos", description = "Eventos de login e de admin, sessões ativas e backchannel logout")
public class EventosResource {

    @Inject
    EventosService service;

    @Inject
    BackchannelService backchannel;

    @Inject
    RegistroChamadas registro;

    @GET
    @Path("/login")
    @Operation(summary = "Eventos de usuário (LOGIN, LOGIN_ERROR, CODE_TO_TOKEN, LOGOUT...)")
    public ResultadoDto<List<EventoLoginDto>> login(
            @QueryParam("tipo") @Pattern(regexp = "^[A-Z_]{3,60}$", message = "Tipo de evento inválido (ex.: LOGIN_ERROR)") String tipo,
            @QueryParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario,
            @QueryParam("max") @DefaultValue("50") @Min(1) @Max(200) int max) {
        return service.login(tipo, usuario, max);
    }

    @GET
    @Path("/admin")
    @Operation(summary = "Eventos de administração (quem mudou o quê no realm)")
    public ResultadoDto<List<EventoAdminDto>> admin(@QueryParam("max") @DefaultValue("50") @Min(1) @Max(200) int max) {
        return service.admin(max);
    }

    @GET
    @Path("/sessoes")
    @Operation(summary = "Sessões ativas nos clients do lab")
    public ResultadoDto<List<SessaoDto>> sessoes() {
        return service.sessoes();
    }

    @DELETE
    @Path("/sessoes/{id}")
    @Operation(summary = "Encerrar uma sessão (dispara o backchannel logout)")
    public ResultadoDto<RemocaoDto> encerrarSessao(@PathParam("id") @Pattern(regexp = "^[A-Za-z0-9_-]{8,80}$",
            message = "Identificador de sessão inválido") String id) {
        return service.encerrarSessao(id);
    }

    @POST
    @Path("/usuarios/{usuario}/logout")
    @Operation(summary = "Encerrar todas as sessões de um usuário")
    public ResultadoDto<RemocaoDto> logoutUsuario(@PathParam("usuario") @Pattern(regexp = Padroes.USUARIO,
            message = Padroes.MENSAGEM_USUARIO) String usuario) {
        return service.logoutUsuario(usuario);
    }

    @GET
    @Path("/backchannel")
    @Operation(summary = "logout_tokens recebidos pelo backend (canal de trás)")
    public ResultadoDto<List<LogoutRecebidoDto>> backchannel() {
        return registro.resultado(backchannel.listar());
    }

    @DELETE
    @Path("/backchannel")
    @Operation(summary = "Limpar a lista de logouts recebidos")
    public ResultadoDto<RemocaoDto> limparBackchannel() {
        int total = backchannel.limpar();
        return registro.resultado(new RemocaoDto(total + " logout(s) recebido(s)", true));
    }

    @GET
    @Path("/backchannel/fluxo")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    @Operation(summary = "Fluxo SSE: cada logout_token recebido aparece aqui na hora")
    public Multi<LogoutRecebidoDto> fluxo() {
        return backchannel.fluxo();
    }
}
