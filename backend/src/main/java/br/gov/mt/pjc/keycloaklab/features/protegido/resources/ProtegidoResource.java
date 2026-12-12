package br.gov.mt.pjc.keycloaklab.features.protegido.resources;

import br.gov.mt.pjc.keycloaklab.features.protegido.dtos.EuDto;
import br.gov.mt.pjc.keycloaklab.features.protegido.dtos.NovoPedidoDto;
import br.gov.mt.pjc.keycloaklab.features.protegido.dtos.PedidoDto;
import br.gov.mt.pjc.keycloaklab.features.protegido.dtos.PedidosDto;
import br.gov.mt.pjc.keycloaklab.features.protegido.dtos.RelatorioDto;
import br.gov.mt.pjc.keycloaklab.features.protegido.services.LojaService;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import io.quarkus.security.Authenticated;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.time.Instant;
import java.util.List;
import java.util.TreeSet;

/**
 * A "API da loja": um resource server de verdade. O quarkus-oidc valida o bearer token (assinatura pela
 * JWKS, iss, exp e aud=lab-api) antes de chegar aqui; os papéis vêm de realm_access.roles e de
 * resource_access.lab-api.roles. Sem envelope didático: é a resposta que qualquer cliente veria.
 */
@Path("/protegido")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
@Authenticated
@SecurityRequirement(name = "bearer")
@Tag(name = "API protegida", description = "Resource server: exige Bearer token do realm lab com aud=lab-api")
public class ProtegidoResource {

    @Inject
    JsonWebToken jwt;

    @Inject
    SecurityIdentity identidade;

    @Inject
    LojaService loja;

    @GET
    @Path("/eu")
    @Operation(summary = "Quem sou eu segundo o token (qualquer token válido)")
    public EuDto eu() {
        return new EuDto(quem(), new TreeSet<>(identidade.getRoles()).stream().toList(), List.copyOf(jwt.getAudience()),
                jwt.getClaim("azp"), jwt.getIssuer(), Instant.ofEpochSecond(jwt.getExpirationTime()), JwtUtils.payload(jwt.getRawToken()));
    }

    @GET
    @Path("/pedidos")
    @RolesAllowed({Lab.PAPEL_CLIENTE, Lab.PAPEL_VENDEDOR, Lab.PAPEL_GERENTE, Lab.PAPEL_PEDIDOS_LER})
    @Operation(summary = "Listar pedidos (cliente vê só os próprios)")
    public PedidosDto pedidos() {
        boolean soCliente = identidade.hasRole(Lab.PAPEL_CLIENTE) && !identidade.hasRole(Lab.PAPEL_VENDEDOR)
                && !identidade.hasRole(Lab.PAPEL_PEDIDOS_LER);
        List<PedidoDto> pedidos = soCliente ? loja.doCliente(quem()) : loja.todos();
        return new PedidosDto(quem(), pedidos);
    }

    @POST
    @Path("/pedidos")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({Lab.PAPEL_VENDEDOR, Lab.PAPEL_PEDIDOS_ESCREVER})
    @Operation(summary = "Registrar um pedido (vendedor, gerente pelo papel composto, ou pedidos:escrever)")
    public Response criar(@Valid NovoPedidoDto pedido) {
        String produto = pedido == null || pedido.getProduto() == null ? "Teclado mecânico" : pedido.getProduto();
        int quantidade = pedido == null || pedido.getQuantidade() == null ? 1 : pedido.getQuantidade();
        return Response.status(Response.Status.CREATED).entity(loja.criar(produto, quantidade, quem())).build();
    }

    @GET
    @Path("/relatorios")
    @RolesAllowed({Lab.PAPEL_GERENTE, Lab.PAPEL_RELATORIOS_VER})
    @Operation(summary = "Relatório de vendas (gerente ou relatorios:ver)")
    public RelatorioDto relatorios() {
        List<PedidoDto> pedidos = loja.todos();
        double total = pedidos.stream().mapToDouble(PedidoDto::getTotal).sum() + 12_500;
        return new RelatorioDto(quem(), Math.round(total * 100) / 100.0,
                Math.round(total / (pedidos.size() + 57) * 100) / 100.0, pedidos.size() + 57);
    }

    private String quem() {
        String usuario = jwt.getClaim("preferred_username");
        return usuario != null ? usuario : jwt.getClaim("azp");
    }
}
