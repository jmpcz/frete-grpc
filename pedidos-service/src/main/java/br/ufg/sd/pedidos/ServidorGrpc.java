package br.ufg.sd.pedidos;

import br.ufg.sd.grpc.GrpcTracing;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.health.v1.HealthCheckResponse;
import io.grpc.protobuf.services.HealthStatusManager;
import io.grpc.protobuf.services.ProtoReflectionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

@Component
@Profile("!test")
public class ServidorGrpc implements ApplicationRunner {

    private static final Logger log = Logger.getLogger(ServidorGrpc.class.getName());

    private final PedidoGrpcService servico;
    private final int porta;

    public ServidorGrpc(PedidoGrpcService servico,
                        @Value("${pedidos.grpc.porta:50052}") int porta) {
        this.servico = servico;
        this.porta = porta;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        HealthStatusManager health = new HealthStatusManager();
        Server servidor = ServerBuilder.forPort(porta)
                .addService(servico)
                .addService(health.getHealthService())
                .addService(ProtoReflectionService.newInstance())
                .intercept(GrpcTracing.serverLogger("pedidos"))
                .build()
                .start();
        health.setStatus("", HealthCheckResponse.ServingStatus.SERVING);

        log.info("pedidos-service ouvindo em 0.0.0.0:" + porta);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Encerrando pedidos-service...");
            servidor.shutdown();
        }));

        servidor.awaitTermination();
    }
}
