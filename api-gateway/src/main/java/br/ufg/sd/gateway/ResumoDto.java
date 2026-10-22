package br.ufg.sd.gateway;

import java.util.Map;

public record ResumoDto(
        long totalPedidos,
        long totalFreteCentavos,
        Map<String, Long> porStatus) {
}
