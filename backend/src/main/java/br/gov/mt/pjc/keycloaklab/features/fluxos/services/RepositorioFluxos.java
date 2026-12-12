package br.gov.mt.pjc.keycloaklab.features.fluxos.services;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Fluxos de código indexados pelo state. Expiram em 10 minutos (o mesmo prazo de um login esquecido). */
@ApplicationScoped
public class RepositorioFluxos {

    static final Duration VALIDADE = Duration.ofMinutes(10);

    private final Map<String, FluxoCodigo> fluxos = new ConcurrentHashMap<>();

    public void guardar(FluxoCodigo fluxo) {
        limpar();
        fluxos.put(fluxo.getState(), fluxo);
    }

    public Optional<FluxoCodigo> buscar(String state) {
        limpar();
        return Optional.ofNullable(state == null ? null : fluxos.get(state));
    }

    private void limpar() {
        Instant limite = Instant.now().minus(VALIDADE);
        fluxos.values().removeIf(fluxo -> fluxo.getCriadoEm().isBefore(limite));
    }
}
