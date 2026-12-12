package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.RequestScoped;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda, durante uma requisição HTTP, as chamadas feitas ao Keycloak, ao LDAP, ao LLDAP, ao
 * Mailpit e à API protegida.
 *
 * <p>É o coração didático do laboratório: os clientes instrumentados registram cada operação aqui
 * e o envelope {@link ResultadoDto} devolve a lista ao frontend.
 */
@RequestScoped
public class RegistroChamadas {

    private final List<ChamadaDto> chamadas = new ArrayList<>();
    private long inicioNanos = System.nanoTime();

    /** Reinicia o cronômetro; chamado por um filtro no início de cada requisição. */
    public void iniciar() {
        inicioNanos = System.nanoTime();
    }

    public void registrar(ChamadaDto chamada) {
        chamadas.add(chamada);
    }

    public List<ChamadaDto> chamadas() {
        return List.copyOf(chamadas);
    }

    public <T> ResultadoDto<T> resultado(T dados) {
        return new ResultadoDto<>(dados, List.copyOf(chamadas), duracaoMs(inicioNanos));
    }

    public double duracaoTotalMs() {
        return duracaoMs(inicioNanos);
    }

    /** Milissegundos desde {@code inicio}, com uma casa decimal. */
    public static double duracaoMs(long inicioNanos) {
        return Math.round((System.nanoTime() - inicioNanos) / 100_000.0) / 10.0;
    }
}
