package br.gov.mt.pjc.keycloaklab.features.sistema.services;

import br.gov.mt.pjc.keycloaklab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.keycloaklab.features.sistema.enums.SituacaoPassoEnum;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Na subida do backend, espera o Keycloak responder e roda o preparar (idempotente). Se o Keycloak não
 * subir a tempo, o backend continua no ar e o aluno prepara pela tela Início.
 */
@ApplicationScoped
public class InicializadorKeycloak {

    private static final Logger LOG = Logger.getLogger(InicializadorKeycloak.class);
    private static final int TENTATIVAS = 30;
    /** Logo depois de ficar saudável, o Keycloak ainda cria o admin bootstrap e responde 503 por alguns segundos. */
    private static final int TENTATIVAS_PREPARAR = 10;

    @ConfigProperty(name = "lab.inicializar")
    boolean inicializar;

    @Inject
    KeycloakClient keycloak;

    @Inject
    PreparacaoService preparacao;

    void aoIniciar(@Observes StartupEvent evento) {
        if (!inicializar) {
            LOG.info("lab.inicializar=false: o realm lab não será preparado automaticamente");
            return;
        }
        if (!aguardarKeycloak()) {
            LOG.warnf("O Keycloak não respondeu em %s. O backend continua no ar; use Preparar na tela Início.", keycloak.url());
            return;
        }
        for (int tentativa = 1; tentativa <= TENTATIVAS_PREPARAR; tentativa++) {
            try {
                PreparacaoDto resultado = preparacao.preparar();
                long criados = resultado.getPassos().stream()
                        .filter(passo -> !SituacaoPassoEnum.JA_EXISTIA.name().equals(passo.getSituacao())).count();
                LOG.infof("Realm lab pronto: %d passos verificados, %d criados ou corrigidos", resultado.getPassos().size(), criados);
                return;
            } catch (RuntimeException e) {
                LOG.warnf("Preparação do lab falhou (tentativa %d de %d): %s", tentativa, TENTATIVAS_PREPARAR, e.getMessage());
                esperar(Math.min(2000L * tentativa, 10000L));
            }
        }
        LOG.error("Não foi possível preparar o realm lab. Veja o erro acima e use Preparar na tela Início.");
    }

    private boolean aguardarKeycloak() {
        for (int tentativa = 1; tentativa <= TENTATIVAS; tentativa++) {
            if (keycloak.responde()) {
                return true;
            }
            LOG.infof("Aguardando o Keycloak em %s (tentativa %d de %d)", keycloak.url(), tentativa, TENTATIVAS);
            esperar(Math.min(1000L * tentativa, 5000L));
        }
        return false;
    }

    private static void esperar(long milissegundos) {
        try {
            Thread.sleep(milissegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
