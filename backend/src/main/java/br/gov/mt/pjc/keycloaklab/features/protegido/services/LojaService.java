package br.gov.mt.pjc.keycloaklab.features.protegido.services;

import br.gov.mt.pjc.keycloaklab.features.protegido.dtos.PedidoDto;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/** Os "dados da loja" que a API protegida devolve: pedidos em memória (somem ao reiniciar). */
@ApplicationScoped
public class LojaService {

    private static final int LIMITE = 50;

    private final List<PedidoDto> pedidos = new CopyOnWriteArrayList<>(List.of(
            new PedidoDto(1, "carla", "Fone de ouvido", 1, 199.9, "PAGO", "bruno"),
            new PedidoDto(2, "diego", "Mouse sem fio", 1, 89.5, "ENVIADO", "bruno"),
            new PedidoDto(3, "carla", "Cabo USB-C", 3, 45.0, "AGUARDANDO", "bruno")));
    private final AtomicLong sequencia = new AtomicLong(3);

    public List<PedidoDto> todos() {
        return List.copyOf(pedidos);
    }

    public List<PedidoDto> doCliente(String cliente) {
        return pedidos.stream().filter(pedido -> pedido.getCliente().equals(cliente)).toList();
    }

    public PedidoDto criar(String produto, int quantidade, String autor) {
        PedidoDto pedido = new PedidoDto(sequencia.incrementAndGet(), "balcão", produto, quantidade,
                Math.round(quantidade * 59.9 * 100) / 100.0, "AGUARDANDO", autor);
        pedidos.add(pedido);
        while (pedidos.size() > LIMITE) {
            pedidos.remove(3);
        }
        return pedido;
    }
}
