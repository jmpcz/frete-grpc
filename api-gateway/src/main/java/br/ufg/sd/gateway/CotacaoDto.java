package br.ufg.sd.gateway;

import br.ufg.sd.frete.v1.CotacaoResponse;

import java.util.List;

public record CotacaoDto(
        long valorTotalCentavos,
        int prazoDiasUteis,
        int pesoTaxadoGramas,
        boolean pesoCubadoAplicado,
        String versaoTabela,
        List<Componente> composicao) {

    public record Componente(String descricao, long valorCentavos) {
    }

    static CotacaoDto de(CotacaoResponse r) {
        return new CotacaoDto(
                r.getValorTotalCentavos(),
                r.getPrazoDiasUteis(),
                r.getPesoTaxadoGramas(),
                r.getPesoCubadoAplicado(),
                r.getVersaoTabela(),
                r.getComposicaoList().stream()
                        .map(c -> new Componente(c.getDescricao(), c.getValorCentavos()))
                        .toList());
    }
}
