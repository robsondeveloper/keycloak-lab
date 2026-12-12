package br.gov.mt.pjc.keycloaklab.features.dispositivo.services;

import br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos.ConsultaDispositivoDto;
import br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos.InicioDispositivoDto;
import br.gov.mt.pjc.keycloaklab.features.dispositivo.enums.SituacaoDispositivoEnum;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.TokensDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.OidcLab;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.PkceUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OAuth 2.0 Device Authorization Grant (RFC 8628): a "TV" pede um código, a pessoa aprova em outro
 * aparelho e a TV fica consultando o token endpoint até sair o token. O device_code fica no backend.
 */
@ApplicationScoped
public class DispositivoService {

    static final String GRANT = "urn:ietf:params:oauth:grant-type:device_code";

    @Inject
    KeycloakClient keycloak;

    @Inject
    OidcLab oidc;

    @Inject
    RegistroChamadas registro;

    private final Map<String, Pedido> pedidos = new ConcurrentHashMap<>();

    private static final class Pedido {
        final String deviceCode;
        final Instant expiraEm;
        int intervalo;
        int tentativas;
        ConsultaDispositivoDto concluido;

        Pedido(String deviceCode, Instant expiraEm, int intervalo) {
            this.deviceCode = deviceCode;
            this.expiraEm = expiraEm;
            this.intervalo = intervalo;
        }
    }

    public ResultadoDto<InicioDispositivoDto> iniciar(String escopo) {
        pedidos.values().removeIf(pedido -> pedido.expiraEm.isBefore(Instant.now().minusSeconds(600)));
        JsonNode resposta = keycloak.exigir(oidc.post(Lab.DEVICE, Lab.CLIENT_DISPOSITIVO,
                "scope", escopo == null || escopo.isBlank() ? "openid profile" : escopo.trim())).getCorpo();
        String id = PkceUtils.aleatorio(12);
        long expira = resposta.path("expires_in").asLong(600);
        int intervalo = resposta.path("interval").asInt(5);
        pedidos.put(id, new Pedido(resposta.path("device_code").asString(), Instant.now().plusSeconds(expira), intervalo));
        return registro.resultado(new InicioDispositivoDto(id, resposta.path("user_code").asString(),
                resposta.path("verification_uri").asString(), resposta.path("verification_uri_complete").asString(null),
                expira, intervalo));
    }

    /** Uma consulta ao token endpoint, como a TV faria a cada intervalo. */
    public ResultadoDto<ConsultaDispositivoDto> consultar(String id) {
        Pedido pedido = pedidos.get(id);
        if (pedido == null) {
            throw new NotFoundException("Pedido de dispositivo não encontrado (venceu ou o backend reiniciou): comece de novo.");
        }
        synchronized (pedido) {
            if (pedido.concluido != null) {
                return registro.resultado(pedido.concluido);
            }
            pedido.tentativas++;
            RespostaKeycloak resposta = keycloak.executar(oidc.token(Lab.CLIENT_DISPOSITIVO,
                    "grant_type", GRANT, "device_code", pedido.deviceCode).aceitar(400, 401));
            if (resposta.sucesso()) {
                TokensDto tokens = TokensDto.de(resposta.getCorpo());
                JsonNode claims = JwtUtils.payload(tokens.getAccessToken());
                pedido.concluido = new ConsultaDispositivoDto(SituacaoDispositivoEnum.CONCLUIDO.name(), null,
                        SituacaoDispositivoEnum.CONCLUIDO.getDescricao(), pedido.tentativas, pedido.intervalo,
                        claims.path("preferred_username").asString(null), tokens, claims);
                return registro.resultado(pedido.concluido);
            }
            String erro = resposta.erroOauth();
            SituacaoDispositivoEnum situacao = switch (erro == null ? "" : erro) {
                case "authorization_pending" -> SituacaoDispositivoEnum.PENDENTE;
                case "slow_down" -> SituacaoDispositivoEnum.DEVAGAR;
                case "expired_token" -> SituacaoDispositivoEnum.EXPIRADO;
                case "access_denied" -> SituacaoDispositivoEnum.NEGADO;
                default -> null;
            };
            if (situacao == null) {
                // invalid_grant, invalid_client...: não é um estado do polling, é erro mesmo
                keycloak.exigir(oidc.token(Lab.CLIENT_DISPOSITIVO, "grant_type", GRANT, "device_code", pedido.deviceCode).silenciosa());
            }
            if (situacao == SituacaoDispositivoEnum.DEVAGAR) {
                pedido.intervalo += 5;
            }
            String descricao = resposta.getCorpo().path("error_description").asString(situacao.getDescricao());
            return registro.resultado(new ConsultaDispositivoDto(situacao.name(), erro, descricao, pedido.tentativas,
                    pedido.intervalo, null, null, null));
        }
    }
}
