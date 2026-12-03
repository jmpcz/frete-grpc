package br.ufg.sd.gateway;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;

import java.util.function.Supplier;

/**
 * Executa uma chamada gRPC com retry por fora do circuit breaker, para que cada tentativa
 * conte na janela do circuito. O timeout continua sendo o deadline de cada chamada.
 */
public class ChamadaResiliente {

    private final CircuitBreaker circuitBreaker;
    private final Retry retryIdempotente;
    private final Retry retryEscrita;

    public ChamadaResiliente(CircuitBreaker circuitBreaker, Retry retryIdempotente, Retry retryEscrita) {
        this.circuitBreaker = circuitBreaker;
        this.retryIdempotente = retryIdempotente;
        this.retryEscrita = retryEscrita;
    }

    public <T> T leitura(Supplier<T> chamada) {
        return executar(retryIdempotente, chamada);
    }

    public <T> T escrita(Supplier<T> chamada) {
        return executar(retryEscrita, chamada);
    }

    private <T> T executar(Retry retry, Supplier<T> chamada) {
        return Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuitBreaker, chamada)).get();
    }
}
