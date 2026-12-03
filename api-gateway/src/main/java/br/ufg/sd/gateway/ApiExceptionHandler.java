package br.ufg.sd.gateway;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/** Respostas de erro no formato RFC 7807 (application/problem+json). */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException e) {
        Map<String, String> erros = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> erros.putIfAbsent(f.getField(), f.getDefaultMessage()));
        Map<String, Object> body = problema(HttpStatus.BAD_REQUEST, "Dados do pedido invalidos");
        body.put("errors", erros);
        return resposta(HttpStatus.BAD_REQUEST, body);
    }

    @ExceptionHandler(StatusRuntimeException.class)
    public ResponseEntity<Map<String, Object>> grpc(StatusRuntimeException e) {
        Status.Code codigo = e.getStatus().getCode();
        HttpStatus http = switch (codigo) {
            case INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case PERMISSION_DENIED -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ALREADY_EXISTS -> HttpStatus.CONFLICT;
            case UNAVAILABLE, DEADLINE_EXCEEDED -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_GATEWAY;
        };
        String descricao = e.getStatus().getDescription();
        return resposta(http, problema(http, descricao != null ? descricao : "Falha ao processar a requisicao"));
    }

    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<Map<String, Object>> circuitoAberto(CallNotPermittedException e) {
        return resposta(HttpStatus.SERVICE_UNAVAILABLE, problema(HttpStatus.SERVICE_UNAVAILABLE,
                "Servico temporariamente indisponivel (circuito aberto). Tente novamente em instantes."));
    }

    private static Map<String, Object> problema(HttpStatus status, String detalhe) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "about:blank");
        body.put("title", status.getReasonPhrase());
        body.put("status", status.value());
        body.put("detail", detalhe);
        // mantido para compatibilidade com clientes que leem "mensagem"
        body.put("mensagem", detalhe);
        return body;
    }

    private static ResponseEntity<Map<String, Object>> resposta(HttpStatus status, Map<String, Object> body) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body);
    }
}
