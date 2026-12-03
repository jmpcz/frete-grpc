package br.ufg.sd.pedidos;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.grpc.Status;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.logging.Logger;

/** Retry + circuit breaker da chamada pedidos-service -> frete-service. */
@Configuration
public class ResilienciaConfig {

    private static final Logger log = Logger.getLogger(ResilienciaConfig.class.getName());

    // So falhas de rede/tempo sao transitorias; INVALID_ARGUMENT e afins falhariam igual na repeticao.
    static boolean falhaTransitoria(Throwable t) {
        Status.Code codigo = Status.fromThrowable(t).getCode();
        return codigo == Status.Code.UNAVAILABLE || codigo == Status.Code.DEADLINE_EXCEEDED;
    }

    @Bean
    Retry freteRetry(@Value("${resiliencia.retry.tentativas:3}") int tentativas,
                     @Value("${resiliencia.retry.espera-ms:200}") long esperaMs) {
        Retry retry = Retry.of("frete", RetryConfig.custom()
                .maxAttempts(tentativas)
                .waitDuration(Duration.ofMillis(esperaMs))
                .retryOnException(ResilienciaConfig::falhaTransitoria)
                .build());
        retry.getEventPublisher().onRetry(e -> log.warning(String.format(
                "[RETRY frete] tentativa %d falhou (%s), repetindo em %dms",
                e.getNumberOfRetryAttempts(), Status.fromThrowable(e.getLastThrowable()).getCode(),
                e.getWaitInterval().toMillis())));
        return retry;
    }

    @Bean
    CircuitBreaker freteCircuitBreaker(@Value("${resiliencia.cb.janela:10}") int janela,
                                       @Value("${resiliencia.cb.limite-falhas-pct:50}") float limiteFalhasPct,
                                       @Value("${resiliencia.cb.aberto-ms:10000}") long abertoMs) {
        CircuitBreaker cb = CircuitBreaker.of("frete", CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(janela)
                // Avalia ja apos metade da janela para o circuito abrir rapido na demo.
                .minimumNumberOfCalls(Math.max(1, janela / 2))
                .failureRateThreshold(limiteFalhasPct)
                .waitDurationInOpenState(Duration.ofMillis(abertoMs))
                .recordException(ResilienciaConfig::falhaTransitoria)
                .build());
        cb.getEventPublisher().onStateTransition(e -> log.warning(
                "[CIRCUIT BREAKER frete] " + e.getStateTransition()));
        return cb;
    }
}
