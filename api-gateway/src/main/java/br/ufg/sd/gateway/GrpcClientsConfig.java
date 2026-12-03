package br.ufg.sd.gateway;

import br.ufg.sd.frete.v1.CotacaoFreteGrpc;
import br.ufg.sd.pedidos.v1.PedidosGrpc;
import br.ufg.sd.usuarios.v1.UsuariosGrpc;
import io.grpc.ClientInterceptors;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GrpcClientsConfig {

    // Em plaintext (local) usa usePlaintext(); com TLS (Cloud Run) usa a seguranca padrao do canal.
    private static ManagedChannel canal(String alvo, boolean tls) {
        ManagedChannelBuilder<?> builder = ManagedChannelBuilder.forTarget(alvo);
        if (!tls) {
            builder.usePlaintext();
        }
        return builder.build();
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel freteChannel(@Value("${gateway.frete.alvo}") String alvo,
                                @Value("${gateway.grpc.tls}") boolean tls) {
        return canal(alvo, tls);
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel pedidosChannel(@Value("${gateway.pedidos.alvo}") String alvo,
                                  @Value("${gateway.grpc.tls}") boolean tls) {
        return canal(alvo, tls);
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel usuariosChannel(@Value("${gateway.usuarios.alvo}") String alvo,
                                   @Value("${gateway.grpc.tls}") boolean tls) {
        return canal(alvo, tls);
    }

    @Bean
    CotacaoFreteGrpc.CotacaoFreteBlockingStub freteStub(@Qualifier("freteChannel") ManagedChannel canal) {
        return CotacaoFreteGrpc.newBlockingStub(ClientInterceptors.intercept(canal, new RequestIdClientInterceptor()));
    }

    @Bean
    PedidosGrpc.PedidosBlockingStub pedidosStub(@Qualifier("pedidosChannel") ManagedChannel canal) {
        return PedidosGrpc.newBlockingStub(ClientInterceptors.intercept(canal, new RequestIdClientInterceptor()));
    }

    @Bean
    UsuariosGrpc.UsuariosBlockingStub usuariosStub(@Qualifier("usuariosChannel") ManagedChannel canal) {
        return UsuariosGrpc.newBlockingStub(ClientInterceptors.intercept(canal, new RequestIdClientInterceptor()));
    }
}
