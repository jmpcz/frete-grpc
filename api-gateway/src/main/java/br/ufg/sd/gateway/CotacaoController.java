package br.ufg.sd.gateway;

import br.ufg.sd.frete.v1.CotacaoFreteGrpc;
import br.ufg.sd.frete.v1.CotacaoRequest;
import br.ufg.sd.frete.v1.Modalidade;
import br.ufg.sd.frete.v1.Pacote;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/cotacoes")
public class CotacaoController {

    private static final long DEADLINE_MS = 5000;

    private final CotacaoFreteGrpc.CotacaoFreteBlockingStub freteStub;

    public CotacaoController(CotacaoFreteGrpc.CotacaoFreteBlockingStub freteStub) {
        this.freteStub = freteStub;
    }

    @PostMapping
    public CotacaoDto cotar(@Valid @RequestBody CotacaoRequestDto req) {
        long valorDeclarado = req.valorDeclaradoCentavos() == null ? 0 : req.valorDeclaradoCentavos();
        CotacaoRequest cotacao = CotacaoRequest.newBuilder()
                .setCotacaoId(UUID.randomUUID().toString().substring(0, 8))
                .setPacote(Pacote.newBuilder()
                        .setPesoGramas(req.pesoGramas())
                        .setComprimentoCm(req.comprimentoCm())
                        .setLarguraCm(req.larguraCm())
                        .setAlturaCm(req.alturaCm())
                        .setValorDeclaradoCentavos(valorDeclarado)
                        .build())
                .setCepOrigem(req.cepOrigem())
                .setCepDestino(req.cepDestino())
                .setModalidade(Modalidade.valueOf(req.modalidade()))
                .build();

        return CotacaoDto.de(freteStub
                .withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .cotar(cotacao));
    }
}
