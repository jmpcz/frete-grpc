package br.ufg.sd.pedidos;

import br.ufg.sd.frete.v1.CotacaoFreteGrpc;
import br.ufg.sd.frete.v1.CotacaoRequest;
import br.ufg.sd.frete.v1.CotacaoResponse;
import br.ufg.sd.frete.v1.Modalidade;
import br.ufg.sd.frete.v1.Pacote;
import br.ufg.sd.pedidos.v1.AtualizarStatusRequest;
import br.ufg.sd.pedidos.v1.CriarPedidoRequest;
import br.ufg.sd.pedidos.v1.Evento;
import br.ufg.sd.pedidos.v1.ListaPedidos;
import br.ufg.sd.pedidos.v1.ListarPedidosRequest;
import br.ufg.sd.pedidos.v1.PedidoResponse;
import br.ufg.sd.pedidos.v1.PedidosGrpc;
import br.ufg.sd.pedidos.v1.ResumoRequest;
import br.ufg.sd.pedidos.v1.ResumoResponse;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

@Service
public class PedidoGrpcService extends PedidosGrpc.PedidosImplBase {

    private static final Logger log = Logger.getLogger(PedidoGrpcService.class.getName());
    private static final long FRETE_DEADLINE_MS = 5000;

    private static final Map<String, List<String>> TRANSICOES = Map.of(
            "CRIADO", List.of("ENVIADO", "CANCELADO"),
            "ENVIADO", List.of("ENTREGUE", "CANCELADO"),
            "ENTREGUE", List.of(),
            "CANCELADO", List.of());

    private final PedidoRepository repositorio;
    private final CotacaoFreteGrpc.CotacaoFreteBlockingStub freteStub;

    public PedidoGrpcService(PedidoRepository repositorio,
                             CotacaoFreteGrpc.CotacaoFreteBlockingStub freteStub) {
        this.repositorio = repositorio;
        this.freteStub = freteStub;
    }

    @Override
    @Transactional
    public void criar(CriarPedidoRequest req, StreamObserver<PedidoResponse> observer) {
        try {
            // Chamada gRPC entre microsservicos: pedidos-service -> frete-service.
            CotacaoResponse cotacao = freteStub
                    .withDeadlineAfter(FRETE_DEADLINE_MS, TimeUnit.MILLISECONDS)
                    .cotar(CotacaoRequest.newBuilder()
                            .setCotacaoId(UUID.randomUUID().toString().substring(0, 8))
                            .setPacote(Pacote.newBuilder()
                                    .setPesoGramas(req.getPesoGramas())
                                    .setComprimentoCm(req.getComprimentoCm())
                                    .setLarguraCm(req.getLarguraCm())
                                    .setAlturaCm(req.getAlturaCm())
                                    .setValorDeclaradoCentavos(req.getValorDeclaradoCentavos())
                                    .build())
                            .setCepOrigem(req.getCepOrigem())
                            .setCepDestino(req.getCepDestino())
                            .setModalidade(Modalidade.valueOf(req.getModalidade()))
                            .build());

            Pedido salvo = repositorio.save(new Pedido(
                    req.getItem(), req.getQuantidade(), req.getDestinatario(),
                    req.getCepOrigem(), req.getCepDestino(), req.getModalidade(),
                    cotacao.getValorTotalCentavos(), cotacao.getPrazoDiasUteis()));

            log.info(String.format("Pedido criado: rastreio=%s, item=%s, frete=%d centavos",
                    salvo.getCodigoRastreio(), salvo.getItem(), salvo.getValorFreteCentavos()));

            observer.onNext(paraResposta(salvo));
            observer.onCompleted();

        } catch (StatusRuntimeException e) {
            log.warning("Falha ao cotar frete no criar pedido: " + e.getStatus());
            observer.onError(e);
        } catch (IllegalArgumentException e) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("Modalidade invalida: " + req.getModalidade()).asRuntimeException());
        } catch (Exception e) {
            log.severe("Erro interno ao criar pedido: " + e);
            observer.onError(Status.INTERNAL.withDescription("Falha ao criar o pedido").asRuntimeException());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void listar(ListarPedidosRequest req, StreamObserver<ListaPedidos> observer) {
        int page = Math.max(req.getPage(), 0);
        int size = req.getSize() > 0 ? req.getSize() : 20;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "criadoEm"));

        String status = req.getStatus() == null ? "" : req.getStatus().toUpperCase();
        String q = req.getQ() == null ? "" : req.getQ().trim();
        Page<Pedido> resultado = repositorio.buscar(status, q, pageable);

        ListaPedidos.Builder lista = ListaPedidos.newBuilder()
                .setTotal(resultado.getTotalElements())
                .setPage(page)
                .setSize(size);
        resultado.forEach(p -> lista.addPedidos(paraResposta(p)));

        observer.onNext(lista.build());
        observer.onCompleted();
    }

    @Override
    @Transactional(readOnly = true)
    public void resumo(ResumoRequest req, StreamObserver<ResumoResponse> observer) {
        ResumoResponse.Builder resp = ResumoResponse.newBuilder()
                .setTotalPedidos(repositorio.count())
                .setTotalFreteCentavos(repositorio.somaFrete());
        for (Object[] linha : repositorio.contarPorStatus()) {
            resp.putPorStatus((String) linha[0], (Long) linha[1]);
        }
        observer.onNext(resp.build());
        observer.onCompleted();
    }

    @Override
    @Transactional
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
        String anterior = pedido.getStatus();
        String novo = req.getNovoStatus();
        if (!TRANSICOES.getOrDefault(anterior, List.of()).contains(novo)) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("Transicao invalida de " + anterior + " para " + novo)
                    .asRuntimeException());
            return;
        }

        pedido.mudarStatus(novo);
        Pedido salvo = repositorio.save(pedido);
        log.info(String.format("Status alterado: rastreio=%s, %s -> %s", salvo.getCodigoRastreio(), anterior, novo));

        observer.onNext(paraResposta(salvo));
        observer.onCompleted();
    }

    private static PedidoResponse paraResposta(Pedido p) {
        PedidoResponse.Builder b = PedidoResponse.newBuilder()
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
                .setCodigoRastreio(p.getCodigoRastreio())
                .setDestinatario(p.getDestinatario())
                .setPrevisaoEntrega(p.getPrevisaoEntrega().toString());
        p.getEventos().forEach(e -> b.addEventos(
                Evento.newBuilder().setStatus(e.getStatus()).setEm(e.getEm().toString()).build()));
        return b.build();
    }
}
