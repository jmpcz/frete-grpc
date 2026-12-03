package br.ufg.sd.pedidos;

import br.ufg.sd.frete.v1.CotacaoFreteGrpc;
import br.ufg.sd.frete.v1.CotacaoRequest;
import br.ufg.sd.frete.v1.CotacaoResponse;
import br.ufg.sd.pedidos.v1.CriarPedidoRequest;
import br.ufg.sd.pedidos.v1.PedidoResponse;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prova a tolerancia a falhas da chamada pedidos -> frete: um frete-service falso
 * (gRPC em processo) sempre responde UNAVAILABLE e conta quantas vezes foi chamado.
 */
@SpringBootTest
@ActiveProfiles("test")
class PedidoResilienciaTest {

    private static final int TENTATIVAS = 3;

    @Autowired
    private PedidoRepository repositorio;

    private final AtomicInteger chamadas = new AtomicInteger();
    private volatile Status.Code respostaDoFrete = Status.Code.UNAVAILABLE;
    private Server freteFalso;
    private ManagedChannel canal;

    @BeforeEach
    void subirFreteFalso() throws Exception {
        repositorio.deleteAll();
        String nome = InProcessServerBuilder.generateName();
        freteFalso = InProcessServerBuilder.forName(nome).directExecutor()
                .addService(new CotacaoFreteGrpc.CotacaoFreteImplBase() {
                    @Override
                    public void cotar(CotacaoRequest req, StreamObserver<CotacaoResponse> obs) {
                        chamadas.incrementAndGet();
                        obs.onError(new StatusRuntimeException(Status.fromCode(respostaDoFrete)));
                    }
                })
                .build().start();
        canal = InProcessChannelBuilder.forName(nome).directExecutor().build();
    }

    @AfterEach
    void derrubar() {
        canal.shutdownNow();
        freteFalso.shutdownNow();
    }

    private PedidoGrpcService servico(boolean fallback, int janelaCb) {
        ResilienciaConfig config = new ResilienciaConfig();
        Retry retry = config.freteRetry(TENTATIVAS, 10);
        CircuitBreaker cb = config.freteCircuitBreaker(janelaCb, 50, 10_000);
        return new PedidoGrpcService(repositorio, CotacaoFreteGrpc.newBlockingStub(canal),
                retry, cb, 1000, fallback);
    }

    private static CriarPedidoRequest pedido() {
        return CriarPedidoRequest.newBuilder()
                .setItem("notebook").setQuantidade(2).setDestinatario("Maria")
                .setCepOrigem("74000000").setCepDestino("01000000").setModalidade("EXPRESSO")
                .setPesoGramas(2200).setComprimentoCm(40).setLarguraCm(30).setAlturaCm(8)
                .setValorDeclaradoCentavos(750000)
                .build();
    }

    @Test
    void freteForaFazRetryEGravaPedidoComCotacaoEstimada() {
        Captura captura = new Captura();
        servico(true, 10).criar(pedido(), captura);

        assertEquals(TENTATIVAS, chamadas.get(), "o retry deve repetir a chamada ao frete");
        assertTrue(captura.erros.isEmpty(), "com fallback o pedido nao pode falhar");
        assertNotNull(captura.valor);
        assertEquals("CRIADO", captura.valor.getStatus());
        assertEquals(PedidoGrpcService.cotacaoEstimada(2200).getValorTotalCentavos(),
                captura.valor.getValorFreteCentavos());
        assertEquals(1, repositorio.count());
    }

    @Test
    void semFallbackPropagaUnavailableAposAsTentativas() {
        Captura captura = new Captura();
        servico(false, 10).criar(pedido(), captura);

        assertEquals(TENTATIVAS, chamadas.get());
        assertEquals(1, captura.erros.size());
        assertEquals(Status.Code.UNAVAILABLE, Status.fromThrowable(captura.erros.get(0)).getCode());
        assertEquals(0, repositorio.count());
    }

    @Test
    void erroDeValidacaoNaoERepetido() {
        respostaDoFrete = Status.Code.INVALID_ARGUMENT;
        Captura captura = new Captura();
        servico(true, 10).criar(pedido(), captura);

        assertEquals(1, chamadas.get(), "INVALID_ARGUMENT nao e transitorio");
        assertEquals(Status.Code.INVALID_ARGUMENT, Status.fromThrowable(captura.erros.get(0)).getCode());
    }

    @Test
    void circuitoAbertoNaoChamaOFrete() {
        // Janela 2: as falhas do primeiro pedido ja abrem o circuito.
        PedidoGrpcService servico = servico(true, 2);
        servico.criar(pedido(), new Captura());
        int chamadasAntes = chamadas.get();

        Captura captura = new Captura();
        servico.criar(pedido(), captura);

        assertEquals(chamadasAntes, chamadas.get(), "com o circuito aberto o frete nao e chamado");
        assertNotNull(captura.valor, "fallback continua atendendo");
    }

    private static final class Captura implements StreamObserver<PedidoResponse> {
        private PedidoResponse valor;
        private final List<Throwable> erros = new ArrayList<>();

        @Override
        public void onNext(PedidoResponse value) {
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
