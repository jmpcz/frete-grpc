package br.ufg.sd.pedidos;

import br.ufg.sd.frete.v1.CotacaoFreteGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cliente gRPC do frete-service: e assim que o pedidos-service cota o frete (chamada entre microsservicos). */
@Configuration
public class FreteClientConfig {

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel freteChannel(@Value("${pedidos.frete.alvo}") String alvo,
                                @Value("${pedidos.frete.tls:false}") boolean tls) {
        ManagedChannelBuilder<?> builder = ManagedChannelBuilder.forTarget(alvo);
        if (!tls) {
            builder.usePlaintext();
        }
        return builder.build();
    }

    @Bean
    CotacaoFreteGrpc.CotacaoFreteBlockingStub freteStub(ManagedChannel freteChannel) {
        return CotacaoFreteGrpc.newBlockingStub(freteChannel);
    }
}
