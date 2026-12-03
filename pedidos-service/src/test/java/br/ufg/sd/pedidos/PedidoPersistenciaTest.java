package br.ufg.sd.pedidos;

import br.ufg.sd.pedidos.v1.AtualizarStatusRequest;
import br.ufg.sd.pedidos.v1.ListaPedidos;
import br.ufg.sd.pedidos.v1.ListarPedidosRequest;
import br.ufg.sd.pedidos.v1.PedidoResponse;
import br.ufg.sd.pedidos.v1.ResumoRequest;
import br.ufg.sd.pedidos.v1.ResumoResponse;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa persistencia, listagem/paginacao, resumo agregado no banco e ciclo de vida.
 * Semeia via repository (nao via criar()), pois criar() chama o frete-service por gRPC.
 */
@SpringBootTest
@ActiveProfiles("test")
class PedidoPersistenciaTest {

    @Autowired
    private PedidoGrpcService servico;

    @Autowired
    private PedidoRepository repositorio;

    @BeforeEach
    void limpar() {
        repositorio.deleteAll();
    }

    private Pedido novoPedido(long freteCentavos) {
        return repositorio.save(new Pedido(
                "notebook", 2, "Maria", "74000000", "01000000", "EXPRESSO", freteCentavos, 4));
    }

    @Test
    void listarDevolveOsPedidosComTotal() {
        novoPedido(1000);
        novoPedido(2000);

        Captura<ListaPedidos> captura = new Captura<>();
        servico.listar(ListarPedidosRequest.getDefaultInstance(), captura);

        assertEquals(2, captura.valor.getPedidosCount());
        assertEquals(2, captura.valor.getTotal());
    }

    @Test
    void resumoAgregaNoBanco() {
        novoPedido(1500);
        novoPedido(2500);

        Captura<ResumoResponse> captura = new Captura<>();
        servico.resumo(ResumoRequest.getDefaultInstance(), captura);

        assertEquals(2, captura.valor.getTotalPedidos());
        assertEquals(4000, captura.valor.getTotalFreteCentavos());
        assertEquals(2L, captura.valor.getPorStatusMap().get("CRIADO"));
    }

    @Test
    void atualizarStatusPersisteNoBanco() {
        Pedido p = novoPedido(1000);

        Captura<PedidoResponse> captura = new Captura<>();
        servico.atualizarStatus(AtualizarStatusRequest.newBuilder()
                .setId(p.getId().toString()).setNovoStatus("ENVIADO").build(), captura);

        assertEquals("ENVIADO", captura.valor.getStatus());
        assertEquals("ENVIADO", repositorio.findById(p.getId()).orElseThrow().getStatus());
    }

    @Test
    void transicaoInvalidaRetornaErro() {
        Pedido p = novoPedido(1000);
        repositorio.save(p);
        p.mudarStatus("ENTREGUE");
        repositorio.save(p);

        Captura<PedidoResponse> captura = new Captura<>();
        servico.atualizarStatus(AtualizarStatusRequest.newBuilder()
                .setId(p.getId().toString()).setNovoStatus("ENVIADO").build(), captura);

        assertFalse(captura.erros.isEmpty());
    }

    @Test
    void filtroPorStatusSoRetornaODoStatus() {
        Pedido enviado = novoPedido(1000);
        enviado.mudarStatus("ENVIADO");
        repositorio.save(enviado);
        novoPedido(2000); // fica CRIADO

        Captura<ListaPedidos> captura = new Captura<>();
        servico.listar(ListarPedidosRequest.newBuilder().setStatus("ENVIADO").build(), captura);

        assertEquals(1, captura.valor.getTotal());
        assertTrue(captura.valor.getPedidosList().stream().allMatch(x -> x.getStatus().equals("ENVIADO")));
    }

    private static final class Captura<T> implements StreamObserver<T> {
        private T valor;
        private final List<Throwable> erros = new ArrayList<>();

        @Override
        public void onNext(T value) {
            this.valor = value;
        }

        @Override
        public void onError(Throwable t) {
            erros.add(t);
        }

        @Override
        public void onCompleted() {
        }
    }
}
