package br.gov.mt.pjc.keycloaklab.core.config;

import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import jakarta.inject.Inject;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/**
 * Marca o início de cada requisição para que {@code duracaoMs} meça a requisição inteira.
 */
public class FiltroCronometro {

    @Inject
    RegistroChamadas registroChamadas;

    @ServerRequestFilter
    public void iniciarCronometro() {
        registroChamadas.iniciar();
    }
}
