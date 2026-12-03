package br.ufg.sd.gateway;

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
        // Autenticacao delegada ao usuarios-service (gRPC); erro UNAUTHENTICATED vira 401 no handler.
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
}
