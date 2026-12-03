package br.ufg.sd.gateway;

import br.ufg.sd.pedidos.v1.AtualizarStatusRequest;
import br.ufg.sd.pedidos.v1.CriarPedidoRequest;
import br.ufg.sd.pedidos.v1.ListaPedidos;
import br.ufg.sd.pedidos.v1.ListarPedidosRequest;
import br.ufg.sd.pedidos.v1.PedidoResponse;
import br.ufg.sd.pedidos.v1.PedidosGrpc;
import br.ufg.sd.pedidos.v1.ResumoRequest;
import br.ufg.sd.pedidos.v1.ResumoResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

    // Cobre as tentativas internas do pedidos-service ao frete (3 x 1,5s + esperas).
    private static final long DEADLINE_MS = 6000;

    private final PedidosGrpc.PedidosBlockingStub pedidosStub;
    private final ChamadaResiliente resiliencia;

    public PedidoController(PedidosGrpc.PedidosBlockingStub pedidosStub,
                            @Qualifier("chamadaPedidos") ChamadaResiliente resiliencia) {
        this.pedidosStub = pedidosStub;
        this.resiliencia = resiliencia;
    }

    @PostMapping
    public ResponseEntity<PedidoCriado> criar(@Valid @RequestBody PedidoRequest req) {
        // O pedidos-service cota o frete (gRPC -> frete-service) e grava, numa unica chamada.
        PedidoResponse salvo = resiliencia.escrita(() -> pedidosStub
                .withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .criar(CriarPedidoRequest.newBuilder()
                        .setItem(req.item())
                        .setQuantidade(req.quantidade())
                        .setCepOrigem(req.cepOrigem())
                        .setCepDestino(req.cepDestino())
                        .setModalidade(req.modalidade())
                        .setPesoGramas(req.pesoGramas())
                        .setComprimentoCm(req.comprimentoCm())
                        .setLarguraCm(req.larguraCm())
                        .setAlturaCm(req.alturaCm())
                        .setValorDeclaradoCentavos(req.valorDeclaradoCentavos() == null ? 0 : req.valorDeclaradoCentavos())
                        .setDestinatario(req.destinatario() == null ? "" : req.destinatario())
                        .build()));

        return ResponseEntity.status(HttpStatus.CREATED).body(new PedidoCriado(
                salvo.getId(), salvo.getStatus(),
                salvo.getValorFreteCentavos(), salvo.getPrazoDiasUteis(),
                "Pedido criado com sucesso"));
    }

    @GetMapping
    public PaginaDto<PedidoDto> listar(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        ListaPedidos lista = resiliencia.leitura(() -> pedidosStub
                .withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .listar(ListarPedidosRequest.newBuilder()
                        .setStatus(status == null ? "" : status)
                        .setQ(q == null ? "" : q)
                        .setPage(page)
                        .setSize(size)
                        .build()));
        return new PaginaDto<>(
                lista.getPedidosList().stream().map(PedidoDto::de).toList(),
                lista.getTotal(), lista.getPage(), lista.getSize());
    }

    @GetMapping("/resumo")
    public ResumoDto resumo() {
        // Agregacao vem pronta do banco (pedidos-service), nao e calculada aqui.
        ResumoResponse r = resiliencia.leitura(() -> pedidosStub
                .withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .resumo(ResumoRequest.getDefaultInstance()));
        return new ResumoDto(r.getTotalPedidos(), r.getTotalFreteCentavos(), r.getPorStatusMap());
    }

    @PatchMapping("/{id}/status")
    public PedidoDto atualizarStatus(@PathVariable("id") String id, @Valid @RequestBody StatusUpdateRequest req) {
        PedidoResponse atualizado = resiliencia.escrita(() -> pedidosStub
                .withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .atualizarStatus(AtualizarStatusRequest.newBuilder()
                        .setId(id)
                        .setNovoStatus(req.status())
                        .build()));
        return PedidoDto.de(atualizado);
    }
}
