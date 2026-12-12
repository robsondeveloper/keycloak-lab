package br.gov.mt.pjc.keycloaklab.features.eventos.services;

import br.gov.mt.pjc.keycloaklab.features.eventos.dtos.LogoutRecebidoDto;
import br.gov.mt.pjc.keycloaklab.shared.constants.Lab;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RequisicaoKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RespostaKeycloak;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.VerificadorJwt;
import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.MascaraUtils;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.operators.multi.processors.BroadcastProcessor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Recebe os logout_tokens que o Keycloak envia ao lab-bff (OIDC Back-Channel Logout 1.0), valida como
 * a especificação manda e publica cada um num fluxo SSE para a tela Sessões e eventos.
 */
@ApplicationScoped
public class BackchannelService {

    private static final Logger LOG = Logger.getLogger(BackchannelService.class);
    private static final String EVENTO = "http://schemas.openid.net/event/backchannel-logout";
    private static final int LIMITE = 50;

    @Inject
    VerificadorJwt verificador;

    @Inject
    KeycloakClient keycloak;

    private final Deque<LogoutRecebidoDto> recebidos = new ConcurrentLinkedDeque<>();
    private final BroadcastProcessor<LogoutRecebidoDto> difusor = BroadcastProcessor.create();
    private final AtomicLong sequencia = new AtomicLong();

    public LogoutRecebidoDto receber(String logoutToken, double duracaoMs) {
        Instant agora = Instant.now();
        JwtUtils.Partes partes = JwtUtils.partes(logoutToken);
        JsonNode payload = partes.payload();
        VerificadorJwt.Verificacao verificacao = verificador.verificar(logoutToken);
        List<String> problemas = new ArrayList<>();
        if (!verificacao.valida()) {
            problemas.add("assinatura: " + verificacao.motivo());
        }
        String issuer = payload.path("iss").asString(null);
        String esperado = keycloak.urlPublica() + "/realms/" + Lab.REALM;
        if (!esperado.equals(issuer)) {
            problemas.add("iss diferente de " + esperado);
        }
        List<String> audiencia = JwtUtils.audiencia(payload);
        if (!audiencia.contains(Lab.CLIENT_BFF)) {
            problemas.add("aud não contém " + Lab.CLIENT_BFF);
        }
        if (!payload.path("events").has(EVENTO)) {
            problemas.add("events sem " + EVENTO);
        }
        if (!payload.has("sid") && !payload.has("sub")) {
            problemas.add("sem sid nem sub");
        }
        if (payload.has("nonce")) {
            problemas.add("logout_token não pode ter nonce");
        }
        String sub = payload.path("sub").asString(null);
        String usuario = usuario(sub);
        String motivo = problemas.isEmpty()
                ? "Válido: assinatura conferida na JWKS (kid " + verificacao.kid() + "), iss, aud, events e sid conferem"
                : String.join("; ", problemas);
        ChamadaDto chamada = new ChamadaDto(ChamadaDto.ALVO_KEYCLOAK,
                "curl -s -X POST http://localhost:28280/v1/fluxos/backchannel-logout -d logout_token=" + MascaraUtils.mascarar(logoutToken),
                "EVENTO", "/v1/fluxos/backchannel-logout", null, duracaoMs, "Keycloak (canal de trás)",
                List.of("Content-Type: application/x-www-form-urlencoded"),
                "logout_token=" + MascaraUtils.mascarar(logoutToken), MascaraUtils.mascarar(payload).toString(),
                problemas.isEmpty() ? null : motivo);
        LogoutRecebidoDto recebido = new LogoutRecebidoDto(sequencia.incrementAndGet(), agora,
                payload.path("sid").asString(null), sub, usuario, issuer, audiencia, payload.path("events"),
                verificacao.valida(), problemas.isEmpty(), motivo, verificacao.kid(), partes.cabecalho(), payload, chamada);
        recebidos.addFirst(recebido);
        while (recebidos.size() > LIMITE) {
            recebidos.removeLast();
        }
        LOG.infof("Backchannel logout recebido: usuário %s, sid %s, válido=%s", usuario, recebido.getSid(), recebido.isValido());
        difusor.onNext(recebido);
        return recebido;
    }

    private String usuario(String sub) {
        if (sub == null) {
            return null;
        }
        try {
            RespostaKeycloak resposta = keycloak.executar(RequisicaoKeycloak.get(Lab.ADMIN_REALM + "/users/" + sub).silenciosa());
            return resposta.sucesso() ? resposta.getCorpo().path("username").asString(null) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public List<LogoutRecebidoDto> listar() {
        return List.copyOf(recebidos);
    }

    public int limpar() {
        int total = recebidos.size();
        recebidos.clear();
        return total;
    }

    public Multi<LogoutRecebidoDto> fluxo() {
        return difusor;
    }
}
