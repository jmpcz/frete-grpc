package br.ufg.sd.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final JwtService jwtService;
    private final UsuarioClient usuarioClient;

    public AuthController(JwtService jwtService, UsuarioClient usuarioClient) {
        this.jwtService = jwtService;
        this.usuarioClient = usuarioClient;
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        UsuarioClient.Usuario u = usuarioClient.autenticar(req.email(), req.senha());
        return ResponseEntity.ok(new TokenResponse(jwtService.gerar(u.email(), u.role())));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest req) {
        // Cadastro publico cria sempre USER (admins sao criados via seed).
        UsuarioClient.Usuario u = usuarioClient.registrar(req.email(), req.senha(), req.nome(), "USER");
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", u.id(), "email", u.email(), "role", u.role()));
    }

    @PostMapping("/trocar-senha")
    public ResponseEntity<Map<String, Object>> trocarSenha(
            @Valid @RequestBody AlterarSenhaRequest req, HttpServletRequest http) {
        String email = (String) http.getAttribute(JwtAuthFilter.ATTR_EMAIL);
        usuarioClient.trocarSenha(email, req.senhaAtual(), req.novaSenha());
        return ResponseEntity.ok(Map.of("mensagem", "Senha alterada com sucesso"));
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<Map<String, Object>> esqueciSenha(@Valid @RequestBody EsqueciSenhaRequest req) {
        // Demo: o token iria por e-mail em producao; aqui e devolvido para concluir o fluxo.
        String token = usuarioClient.solicitarReset(req.email());
        return ResponseEntity.ok(Map.of(
                "token", token,
                "mensagem", "Use este token para redefinir a senha (em producao seria enviado por e-mail)"));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Map<String, Object>> redefinirSenha(@Valid @RequestBody RedefinirSenhaRequest req) {
        usuarioClient.redefinirSenha(req.token(), req.novaSenha());
        return ResponseEntity.ok(Map.of("mensagem", "Senha redefinida com sucesso"));
    }
}
