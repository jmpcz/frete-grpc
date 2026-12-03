package br.ufg.sd.gateway;

import br.ufg.sd.pedidos.v1.PedidoResponse;

import java.util.List;

public record PedidoDto(
        String id,
        String codigoRastreio,
        String item,
        int quantidade,
        String destinatario,
        String cepOrigem,
        String cepDestino,
        String modalidade,
        long valorFreteCentavos,
        int prazoDiasUteis,
        String previsaoEntrega,
        String status,
        String criadoEm,
        List<EventoDto> eventos) {

    public record EventoDto(String status, String em) {
    }

    static PedidoDto de(PedidoResponse p) {
        return new PedidoDto(
                p.getId(), p.getCodigoRastreio(), p.getItem(), p.getQuantidade(), p.getDestinatario(),
                p.getCepOrigem(), p.getCepDestino(), p.getModalidade(),
                p.getValorFreteCentavos(), p.getPrazoDiasUteis(), p.getPrevisaoEntrega(),
                p.getStatus(), p.getCriadoEm(),
                p.getEventosList().stream().map(e -> new EventoDto(e.getStatus(), e.getEm())).toList());
    }
}
