package br.ufg.sd.gateway;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
@Order(2)
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIXO = "Bearer ";

    public static final String ATTR_EMAIL = "usuarioEmail";
    public static final String ATTR_ROLE = "usuarioRole";

    // Rotas publicas (nao exigem token).
    private static final Set<String> PUBLICAS = Set.of("/health", "/api/v1/auth/login");

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return PUBLICAS.contains(uri)
                || uri.startsWith("/actuator")
                || uri.startsWith("/swagger-ui")
                || uri.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(PREFIXO)) {
            erro(response, HttpStatus.UNAUTHORIZED, "Token ausente ou invalido");
            return;
        }

        JwtService.Sessao sessao;
        try {
            sessao = jwtService.validar(header.substring(PREFIXO.length()));
        } catch (JwtException e) {
            erro(response, HttpStatus.UNAUTHORIZED, "Token ausente ou invalido");
            return;
        }

        if (exigeAdmin(request) && !"ADMIN".equals(sessao.role())) {
            erro(response, HttpStatus.FORBIDDEN, "Acesso restrito a administradores");
            return;
        }

        request.setAttribute(ATTR_EMAIL, sessao.email());
        request.setAttribute(ATTR_ROLE, sessao.role());
        chain.doFilter(request, response);
    }

    /** Rotas que exigem role ADMIN: registrar usuario e alterar status de pedido. */
    private static boolean exigeAdmin(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String metodo = request.getMethod();
        if (HttpMethod.POST.matches(metodo) && uri.equals("/api/v1/auth/register")) {
            return true;
        }
        return HttpMethod.PATCH.matches(metodo) && uri.matches("/api/v1/pedidos/[^/]+/status");
    }

    private static void erro(HttpServletResponse response, HttpStatus status, String detalhe) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write(String.format(
                "{\"type\":\"about:blank\",\"title\":\"%s\",\"status\":%d,\"detail\":\"%s\"}",
                status.getReasonPhrase(), status.value(), detalhe));
    }
}
