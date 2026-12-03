package br.ufg.sd.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Rate limit simples por IP no /auth/login, protegendo contra brute-force. */
@Component
@Order(0)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long JANELA_MS = 60_000;
    private static final String ROTA_LOGIN = "/api/v1/auth/login";

    private final int limitePorMinuto;
    private final Map<String, Deque<Long>> acessos = new ConcurrentHashMap<>();

    public RateLimitFilter(@Value("${gateway.ratelimit.login-por-minuto:10}") int limitePorMinuto) {
        this.limitePorMinuto = limitePorMinuto;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !(HttpMethod.POST.matches(request.getMethod()) && ROTA_LOGIN.equals(request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        long agora = System.currentTimeMillis();
        Deque<Long> janela = acessos.computeIfAbsent(ip, k -> new ArrayDeque<>());

        boolean bloqueado;
        synchronized (janela) {
            while (!janela.isEmpty() && agora - janela.peekFirst() > JANELA_MS) {
                janela.pollFirst();
            }
            bloqueado = janela.size() >= limitePorMinuto;
            if (!bloqueado) {
                janela.addLast(agora);
            }
        }

        if (bloqueado) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write(
                    "{\"type\":\"about:blank\",\"title\":\"Too Many Requests\",\"status\":429,"
                            + "\"detail\":\"Muitas tentativas de login; tente novamente em instantes\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
