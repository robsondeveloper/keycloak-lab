package br.gov.mt.pjc.keycloaklab.features.federacao.resources;

import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.EntradaLdapDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.ProvedorLdapDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.SenhaDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.SincronizacaoDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.SincronizarDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.dtos.UsuariosFederadosDto;
import br.gov.mt.pjc.keycloaklab.features.federacao.services.FederacaoService;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.UsuarioDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import br.gov.mt.pjc.keycloaklab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/federacao")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Federação LDAP", description = "User federation com o LLDAP: diretório, importação, sincronização e senhas")
public class FederacaoResource {

    @Inject
    FederacaoService service;

    @GET
    @Path("/provedor")
    @Operation(summary = "Configuração do provedor LDAP lab-lldap e seus mappers")
    public ResultadoDto<ProvedorLdapDto> provedor() {
        return service.provedor();
    }

    @GET
    @Path("/ldap")
    @Operation(summary = "Buscar no diretório pelo protocolo LDAP (JNDI)")
    public ResultadoDto<List<EntradaLdapDto>> ldap(@QueryParam("uid") @Pattern(regexp = Padroes.USUARIO,
            message = Padroes.MENSAGEM_USUARIO) String uid) {
        return service.ldap(uid);
    }

    @GET
    @Path("/usuarios")
    @Operation(summary = "Quem do LDAP já foi importado para o banco do Keycloak")
    public ResultadoDto<UsuariosFederadosDto> usuarios() {
        return service.usuarios();
    }

    @POST
    @Path("/sincronizar")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Sincronizar usuários (completa ou só alterados)")
    public ResultadoDto<SincronizacaoDto> sincronizar(@Valid @NotNull SincronizarDto corpo) {
        return service.sincronizar(corpo.getTipo());
    }

    @POST
    @Path("/senha")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Trocar a senha pelo Keycloak (em READ_ONLY, usuário do LDAP é recusado)")
    public ResultadoDto<UsuarioDto> senha(@Valid @NotNull SenhaDto corpo) {
        return service.senha(corpo.getUsuario(), corpo.getNovaSenha());
    }

    @DELETE
    @Path("/importados")
    @Operation(summary = "Apagar as cópias locais dos usuários do LDAP (o diretório não muda)")
    public ResultadoDto<List<RemocaoDto>> removerImportados() {
        return service.removerImportados();
    }
}
