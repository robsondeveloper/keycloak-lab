package br.gov.mt.pjc.keycloaklab.features.tokens.resources;

import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.AnatomiaTokenDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.IntrospeccaoDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.LogoutDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.RenovarDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.RespostaApiDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.RevogacaoDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.RevogarDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.TokenDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.TokensRenovadosDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.dtos.UrlNavegadorDto;
import br.gov.mt.pjc.keycloaklab.features.tokens.services.TokensService;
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

@Path("/tokens")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Tokens", description = "Anatomia do JWT, JWKS, introspecção, userinfo, refresh, revogação e logout")
public class TokensResource {

    @Inject
    TokensService service;

    @POST
    @Path("/decodificar")
    @Operation(summary = "Decodificar o JWT e conferir a assinatura com a JWKS")
    public ResultadoDto<AnatomiaTokenDto> decodificar(@Valid @NotNull TokenDto corpo) {
        return service.decodificar(corpo.getToken());
    }

    @POST
    @Path("/introspectar")
    @Operation(summary = "Perguntar ao Keycloak se o token está ativo (RFC 7662, como lab-api)")
    public ResultadoDto<IntrospeccaoDto> introspectar(@Valid @NotNull TokenDto corpo) {
        return service.introspectar(corpo.getToken());
    }

    @POST
    @Path("/userinfo")
    @Operation(summary = "Chamar o userinfo com o access token")
    public ResultadoDto<RespostaApiDto> userinfo(@Valid @NotNull TokenDto corpo) {
        return service.userinfo(corpo.getToken());
    }

    @POST
    @Path("/renovar")
    @Operation(summary = "Trocar o refresh token por tokens novos")
    public ResultadoDto<TokensRenovadosDto> renovar(@Valid @NotNull RenovarDto corpo) {
        return service.renovar(corpo.getRefreshToken(), corpo.getClient());
    }

    @POST
    @Path("/revogar")
    @Operation(summary = "Revogar um access ou refresh token (RFC 7009)")
    public ResultadoDto<RevogacaoDto> revogar(@Valid @NotNull RevogarDto corpo) {
        return service.revogar(corpo.getToken(), corpo.getTipo(), corpo.getClient());
    }

    @POST
    @Path("/logout")
    @Operation(summary = "Montar a URL de logout (RP-Initiated Logout) para o navegador abrir")
    public ResultadoDto<UrlNavegadorDto> logout(@Valid @NotNull LogoutDto corpo) {
        return service.logout(corpo.getIdToken());
    }
}
