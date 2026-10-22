package br.ufg.sd.pedidos;

import br.ufg.sd.pedidos.v1.AtualizarStatusRequest;
import br.ufg.sd.pedidos.v1.ListaPedidos;
import br.ufg.sd.pedidos.v1.ListarPedidosRequest;
import br.ufg.sd.pedidos.v1.PedidoResponse;
import br.ufg.sd.pedidos.v1.PedidosGrpc;
import br.ufg.sd.pedidos.v1.SalvarPedidoRequest;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class PedidoGrpcService extends PedidosGrpc.PedidosImplBase {

    private static final Logger log = Logger.getLogger(PedidoGrpcService.class.getName());

    private static final Map<String, List<String>> TRANSICOES = Map.of(
            "CRIADO", List.of("ENVIADO", "CANCELADO"),
            "ENVIADO", List.of("ENTREGUE", "CANCELADO"),
            "ENTREGUE", List.of(),
            "CANCELADO", List.of());

    private final PedidoRepository repositorio;

    public PedidoGrpcService(PedidoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public void salvar(SalvarPedidoRequest req, StreamObserver<PedidoResponse> observer) {
        Pedido salvo = repositorio.save(new Pedido(
                req.getItem(),
                req.getQuantidade(),
                req.getCepOrigem(),
                req.getCepDestino(),
                req.getModalidade(),
                req.getValorFreteCentavos(),
                req.getPrazoDiasUteis()));

        log.info(String.format("Pedido salvo: id=%s, item=%s, quantidade=%d",
                salvo.getId(), salvo.getItem(), salvo.getQuantidade()));

        observer.onNext(paraResposta(salvo));
        observer.onCompleted();
    }

    @Override
    public void listar(ListarPedidosRequest req, StreamObserver<ListaPedidos> observer) {
        ListaPedidos.Builder lista = ListaPedidos.newBuilder();
        repositorio.findAllByOrderByCriadoEmDesc().forEach(p -> lista.addPedidos(paraResposta(p)));
        observer.onNext(lista.build());
        observer.onCompleted();
    }

    @Override
    public void atualizarStatus(AtualizarStatusRequest req, StreamObserver<PedidoResponse> observer) {
        UUID id;
        try {
            id = UUID.fromString(req.getId());
        } catch (IllegalArgumentException e) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription("ID invalido").asRuntimeException());
            return;
        }

        Optional<Pedido> encontrado = repositorio.findById(id);
        if (encontrado.isEmpty()) {
            observer.onError(Status.NOT_FOUND
                    .withDescription("Pedido nao encontrado: " + req.getId()).asRuntimeException());
            return;
        }

        Pedido pedido = encontrado.get();
        String novo = req.getNovoStatus();
        if (!TRANSICOES.getOrDefault(pedido.getStatus(), List.of()).contains(novo)) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("Transicao invalida de " + pedido.getStatus() + " para " + novo)
                    .asRuntimeException());
            return;
        }

        pedido.mudarStatus(novo);
        Pedido salvo = repositorio.save(pedido);
        log.info(String.format("Status alterado: id=%s, %s -> %s", salvo.getId(), pedido.getStatus(), novo));

        observer.onNext(paraResposta(salvo));
        observer.onCompleted();
    }

    private static PedidoResponse paraResposta(Pedido p) {
        return PedidoResponse.newBuilder()
                .setId(p.getId().toString())
                .setItem(p.getItem())
                .setQuantidade(p.getQuantidade())
                .setCepOrigem(p.getCepOrigem())
                .setCepDestino(p.getCepDestino())
                .setModalidade(p.getModalidade())
                .setValorFreteCentavos(p.getValorFreteCentavos())
                .setStatus(p.getStatus())
                .setCriadoEm(p.getCriadoEm().toString())
                .setPrazoDiasUteis(p.getPrazoDiasUteis())
                .build();
    }
}
