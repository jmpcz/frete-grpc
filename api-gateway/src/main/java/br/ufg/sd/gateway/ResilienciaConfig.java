package br.ufg.sd.gateway;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.grpc.Status;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.function.Predicate;
import java.util.logging.Logger;

/** Retry + circuit breaker das chamadas gateway -> microsservicos gRPC. */
@Configuration
public class ResilienciaConfig {

    private static final Logger log = Logger.getLogger(ResilienciaConfig.class.getName());

    static boolean falhaTransitoria(Throwable t) {
        Status.Code codigo = Status.fromThrowable(t).getCode();
        return codigo == Status.Code.UNAVAILABLE || codigo == Status.Code.DEADLINE_EXCEEDED;
    }

    // UNAVAILABLE indica que a chamada nao chegou ao servico; num DEADLINE_EXCEEDED o pedido
    // pode ter sido gravado, e repetir uma criacao duplicaria o pedido.
    static boolean semEfeitoColateral(Throwable t) {
        return Status.fromThrowable(t).getCode() == Status.Code.UNAVAILABLE;
    }

    private static Retry retry(String nome, int tentativas, long esperaMs, Predicate<Throwable> repetirSe) {
        Retry retry = Retry.of(nome, RetryConfig.custom()
                .maxAttempts(tentativas)
                .waitDuration(Duration.ofMillis(esperaMs))
                .retryOnException(repetirSe)
                .build());
        retry.getEventPublisher().onRetry(e -> log.warning(String.format(
                "[RETRY %s] tentativa %d falhou (%s), repetindo em %dms", nome,
                e.getNumberOfRetryAttempts(), Status.fromThrowable(e.getLastThrowable()).getCode(),
                e.getWaitInterval().toMillis())));
        return retry;
    }

    /** Para leituras e cotacoes (idempotentes). */
    @Bean
    Retry retryIdempotente(@Value("${resiliencia.retry.tentativas:3}") int tentativas,
                           @Value("${resiliencia.retry.espera-ms:200}") long esperaMs) {
        return retry("idempotente", tentativas, esperaMs, ResilienciaConfig::falhaTransitoria);
    }

    /** Para escritas (criar pedido, mudar status). */
    @Bean
    Retry retryEscrita(@Value("${resiliencia.retry.tentativas:3}") int tentativas,
                       @Value("${resiliencia.retry.espera-ms:200}") long esperaMs) {
        return retry("escrita", tentativas, esperaMs, ResilienciaConfig::semEfeitoColateral);
    }

    @Bean
    CircuitBreakerRegistry circuitBreakers(@Value("${resiliencia.cb.janela:10}") int janela,
                                           @Value("${resiliencia.cb.limite-falhas-pct:50}") float limiteFalhasPct,
                                           @Value("${resiliencia.cb.aberto-ms:10000}") long abertoMs) {
        return CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(janela)
                .minimumNumberOfCalls(Math.max(1, janela / 2))
                .failureRateThreshold(limiteFalhasPct)
                .waitDurationInOpenState(Duration.ofMillis(abertoMs))
                .recordException(ResilienciaConfig::falhaTransitoria)
                .build());
    }

    // Um circuito por servico: o frete fora nao deve bloquear as chamadas ao pedidos.
    private static CircuitBreaker circuito(CircuitBreakerRegistry registro, String servico) {
        CircuitBreaker cb = registro.circuitBreaker(servico);
        cb.getEventPublisher().onStateTransition(e -> log.warning(
                "[CIRCUIT BREAKER " + servico + "] " + e.getStateTransition()));
        return cb;
    }

    @Bean
    ChamadaResiliente chamadaFrete(CircuitBreakerRegistry circuitBreakers,
                                   @Qualifier("retryIdempotente") Retry idempotente,
                                   @Qualifier("retryEscrita") Retry escrita) {
        return new ChamadaResiliente(circuito(circuitBreakers, "frete"), idempotente, escrita);
    }

    @Bean
    ChamadaResiliente chamadaPedidos(CircuitBreakerRegistry circuitBreakers,
                                     @Qualifier("retryIdempotente") Retry idempotente,
                                     @Qualifier("retryEscrita") Retry escrita) {
        return new ChamadaResiliente(circuito(circuitBreakers, "pedidos"), idempotente, escrita);
    }
}
