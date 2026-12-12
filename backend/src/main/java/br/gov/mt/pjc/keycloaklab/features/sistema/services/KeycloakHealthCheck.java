package br.gov.mt.pjc.keycloaklab.features.sistema.services;

import br.gov.mt.pjc.keycloaklab.shared.keycloak.KeycloakClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/** Pronto quando o Keycloak responde (mesmo sem o realm lab: preparar faz parte do lab). GET /q/health/ready */
@Readiness
@ApplicationScoped
public class KeycloakHealthCheck implements HealthCheck {

    @Inject
    KeycloakClient keycloak;

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.named("keycloak")
                .status(keycloak.responde())
                .withData("url", keycloak.url())
                .build();
    }
}
