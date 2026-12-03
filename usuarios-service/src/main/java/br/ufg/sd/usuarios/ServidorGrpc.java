package br.ufg.sd.usuarios;

import br.ufg.sd.grpc.GrpcTracing;
import io.grpc.Server;
import io.grpc.ServerBuilder;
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

    private final UsuarioGrpcService servico;
    private final int porta;

    public ServidorGrpc(UsuarioGrpcService servico,
                        @Value("${usuarios.grpc.porta:50053}") int porta) {
        this.servico = servico;
        this.porta = porta;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Server servidor = ServerBuilder.forPort(porta)
                .addService(servico)
                .addService(ProtoReflectionService.newInstance())
                .intercept(GrpcTracing.serverLogger("usuarios"))
                .build()
                .start();

        log.info("usuarios-service ouvindo em 0.0.0.0:" + porta);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Encerrando usuarios-service...");
            servidor.shutdown();
        }));

        servidor.awaitTermination();
    }
}
