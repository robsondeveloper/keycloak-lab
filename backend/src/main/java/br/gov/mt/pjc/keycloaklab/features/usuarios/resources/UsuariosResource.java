package br.gov.mt.pjc.keycloaklab.features.usuarios.resources;

import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.AtributosDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.GrupoDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.LigadoDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.MapperDepartamentoDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.NovoUsuarioDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.PapelDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.PapelPedidoDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.TokenExemploDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.dtos.UsuarioDto;
import br.gov.mt.pjc.keycloaklab.features.usuarios.services.UsuariosService;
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
import jakarta.ws.rs.DefaultValue;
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

@Path("/usuarios")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Usuários", description = "Usuários, grupos, papéis de realm, atributos e protocol mappers")
public class UsuariosResource {

    @Inject
    UsuariosService service;

    @GET
    @Operation(summary = "Listar usuários (com federação, listar também importa do LDAP)")
    public ResultadoDto<List<UsuarioDto>> listar() {
        return service.listar();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Criar usuário local (a senha passa pela política do realm)")
    public ResultadoDto<UsuarioDto> criar(@Valid @NotNull NovoUsuarioDto corpo) {
        return service.criar(corpo);
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Remover usuário")
    public ResultadoDto<RemocaoDto> remover(@PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id) {
        return service.remover(id);
    }

    @GET
    @Path("/grupos")
    @Operation(summary = "Grupos e seus papéis de realm")
    public ResultadoDto<List<GrupoDto>> grupos() {
        return service.grupos();
    }

    @GET
    @Path("/papeis")
    @Operation(summary = "Papéis de realm (com os compostos)")
    public ResultadoDto<List<PapelDto>> papeis() {
        return service.papeis();
    }

    @PUT
    @Path("/{id}/grupos/{grupoId}")
    @Operation(summary = "Pôr o usuário num grupo")
    public ResultadoDto<UsuarioDto> entrarNoGrupo(
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id,
            @PathParam("grupoId") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String grupoId) {
        return service.entrarNoGrupo(id, grupoId);
    }

    @DELETE
    @Path("/{id}/grupos/{grupoId}")
    @Operation(summary = "Tirar o usuário de um grupo")
    public ResultadoDto<UsuarioDto> sairDoGrupo(
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id,
            @PathParam("grupoId") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String grupoId) {
        return service.sairDoGrupo(id, grupoId);
    }

    @POST
    @Path("/{id}/papeis")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Atribuir um papel de realm direto ao usuário")
    public ResultadoDto<UsuarioDto> adicionarPapel(
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id,
            @Valid @NotNull PapelPedidoDto corpo) {
        return service.adicionarPapel(id, corpo.getPapel());
    }

    @DELETE
    @Path("/{id}/papeis/{papel}")
    @Operation(summary = "Retirar um papel de realm do usuário")
    public ResultadoDto<UsuarioDto> removerPapel(
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id,
            @PathParam("papel") @Pattern(regexp = "^[A-Za-z0-9:._-]{1,60}$", message = "Papel inválido") String papel) {
        return service.removerPapel(id, papel);
    }

    @PUT
    @Path("/{id}/atributos")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Gravar o atributo departamento")
    public ResultadoDto<UsuarioDto> atributos(
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id,
            @Valid @NotNull AtributosDto corpo) {
        return service.atributos(id, corpo.getDepartamento());
    }

    @GET
    @Path("/{id}/token-exemplo")
    @Operation(summary = "Token que seria emitido agora para o usuário nesse client")
    public ResultadoDto<TokenExemploDto> tokenExemplo(
            @PathParam("id") @Pattern(regexp = Padroes.UUID, message = Padroes.MENSAGEM_UUID) String id,
            @QueryParam("client") @DefaultValue("lab-bff") @Pattern(regexp = Padroes.CLIENT_LAB, message = Padroes.MENSAGEM_CLIENT_LAB) String client) {
        return service.tokenExemplo(id, client);
    }

    @GET
    @Path("/mapper-departamento")
    @Operation(summary = "O mapper do claim departamento está ligado?")
    public ResultadoDto<MapperDepartamentoDto> mapperDepartamento() {
        return service.mapperDepartamento();
    }

    @PUT
    @Path("/mapper-departamento")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Ligar ou desligar o mapper do claim departamento")
    public ResultadoDto<MapperDepartamentoDto> mapperDepartamento(@Valid @NotNull LigadoDto corpo) {
        return service.mapperDepartamento(corpo.getLigado());
    }
}
