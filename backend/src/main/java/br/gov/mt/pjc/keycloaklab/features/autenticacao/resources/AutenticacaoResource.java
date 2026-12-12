package br.gov.mt.pjc.keycloaklab.features.autenticacao.resources;

import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.AcaoRequeridaDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.AcaoRequeridaPedidoDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.AcoesEmailDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.AcoesUsuarioDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.EmailDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.EmailResumoDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.EnvioEmailDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.FluxoStepUpDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.ForcaBrutaDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos.SegurancaUsuarioDto;
import br.gov.mt.pjc.keycloaklab.features.autenticacao.services.AutenticacaoService;
import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/autenticacao")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Autenticação forte", description = "E-mails de ação, força bruta, ações requeridas, OTP e step-up")
public class AutenticacaoResource {

    private static final String ALIAS = "^[A-Za-z_-]{3,60}$";

    @Inject
    AutenticacaoService service;

    @POST
    @Path("/acoes-email")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Enviar e-mail de ações (execute-actions-email) e ler a mensagem no Mailpit")
    public ResultadoDto<EnvioEmailDto> acoesEmail(@Valid @NotNull AcoesEmailDto corpo) {
        return service.acoesEmail(corpo.getUsuario(), corpo.getAcoes(), corpo.getValidadeSegundos());
    }

    @GET
    @Path("/emails")
    @Operation(summary = "E-mails que chegaram ao Mailpit")
    public ResultadoDto<List<EmailResumoDto>> emails(@QueryParam("para") @Email(message = "E-mail inválido") String para) {
        return service.emails(para);
    }

    @GET
    @Path("/emails/{id}")
    @Operation(summary = "Texto e links de um e-mail")
    public ResultadoDto<EmailDto> email(@PathParam("id") @Pattern(regexp = "^[A-Za-z0-9_-]{6,40}$", message = "Identificador inválido") String id) {
        return service.detalheEmail(id);
    }

    @DELETE
    @Path("/emails")
    @Operation(summary = "Esvaziar a caixa do Mailpit")
    public ResultadoDto<RemocaoDto> limparEmails() {
        return service.limparEmails();
    }

    @GET
    @Path("/forca-bruta/{usuario}")
    @Operation(summary = "Falhas de login e bloqueio temporário do usuário")
    public ResultadoDto<ForcaBrutaDto> forcaBruta(@PathParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario) {
        return service.forcaBruta(usuario);
    }

    @DELETE
    @Path("/forca-bruta/{usuario}")
    @Operation(summary = "Desbloquear o usuário (zera as falhas)")
    public ResultadoDto<ForcaBrutaDto> desbloquear(@PathParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario) {
        return service.desbloquear(usuario);
    }

    @GET
    @Path("/acoes-requeridas")
    @Operation(summary = "Ações requeridas do realm (CONFIGURE_TOTP, UPDATE_PASSWORD...)")
    public ResultadoDto<List<AcaoRequeridaDto>> acoesRequeridas() {
        return service.acoesRequeridas();
    }

    @PUT
    @Path("/acoes-requeridas/{alias}")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Habilitar/desabilitar uma ação requerida ou torná-la padrão")
    public ResultadoDto<AcaoRequeridaDto> acaoRequerida(@PathParam("alias") @Pattern(regexp = ALIAS, message = "Alias inválido") String alias,
                                                       @Valid @NotNull AcaoRequeridaPedidoDto corpo) {
        return service.acaoRequerida(alias, corpo.getHabilitada(), corpo.getPadrao());
    }

    @GET
    @Path("/usuarios/{usuario}")
    @Operation(summary = "Credenciais e ações pendentes do usuário")
    public ResultadoDto<SegurancaUsuarioDto> seguranca(@PathParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario) {
        return service.seguranca(usuario);
    }

    @PUT
    @Path("/usuarios/{usuario}/acoes")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Definir as ações requeridas do usuário (ex.: CONFIGURE_TOTP)")
    public ResultadoDto<SegurancaUsuarioDto> definirAcoes(@PathParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario,
                                                         @Valid @NotNull AcoesUsuarioDto corpo) {
        return service.definirAcoes(usuario, corpo.getAcoes());
    }

    @DELETE
    @Path("/usuarios/{usuario}/credenciais/{id}")
    @Operation(summary = "Remover uma credencial (ex.: o OTP) do usuário")
    public ResultadoDto<SegurancaUsuarioDto> removerCredencial(
            @PathParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario,
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id) {
        return service.removerCredencial(usuario, id);
    }

    @GET
    @Path("/step-up")
    @Operation(summary = "O fluxo de step-up (acr → nível) e quem o usa")
    public ResultadoDto<FluxoStepUpDto> stepUp() {
        return service.stepUp();
    }
}
