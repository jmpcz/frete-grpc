package br.ufg.sd.grpc;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;

import java.util.logging.Logger;

/** Propagacao do id de correlacao (x-request-id) entre gateway e microsservicos. */
public final class GrpcTracing {

    public static final Metadata.Key<String> REQUEST_ID =
            Metadata.Key.of("x-request-id", Metadata.ASCII_STRING_MARSHALLER);

    private GrpcTracing() {
    }

    /** Interceptor de servidor que loga o request-id recebido em cada chamada. */
    public static ServerInterceptor serverLogger(String servico) {
        Logger log = Logger.getLogger("grpc." + servico);
        return new ServerInterceptor() {
            @Override
            public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                    ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
                String id = headers.get(REQUEST_ID);
                log.info("[req=" + (id != null ? id : "-") + "] "
                        + call.getMethodDescriptor().getFullMethodName());
                return next.startCall(call, headers);
            }
        };
    }
}
