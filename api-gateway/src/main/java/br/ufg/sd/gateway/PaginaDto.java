package br.ufg.sd.gateway;

import java.util.List;

public record PaginaDto<T>(
        List<T> conteudo,
        long total,
        int page,
        int size) {
}
