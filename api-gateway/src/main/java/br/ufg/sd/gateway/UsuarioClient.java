package br.ufg.sd.gateway;

import br.ufg.sd.usuarios.v1.AutenticarRequest;
import br.ufg.sd.usuarios.v1.RedefinirSenhaRequest;
import br.ufg.sd.usuarios.v1.RegistrarRequest;
import br.ufg.sd.usuarios.v1.SolicitarResetRequest;
import br.ufg.sd.usuarios.v1.TrocarSenhaRequest;
import br.ufg.sd.usuarios.v1.UsuarioResponse;
import br.ufg.sd.usuarios.v1.UsuariosGrpc;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Fachada sobre o stub gRPC do usuarios-service (facilita teste e isola o gRPC do controller). */
@Component
public class UsuarioClient {

    private static final long DEADLINE_MS = 5000;

    private final UsuariosGrpc.UsuariosBlockingStub stub;

    public UsuarioClient(UsuariosGrpc.UsuariosBlockingStub stub) {
        this.stub = stub;
    }

    public Usuario autenticar(String email, String senha) {
        UsuarioResponse u = stub.withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .autenticar(AutenticarRequest.newBuilder().setEmail(email).setSenha(senha).build());
        return Usuario.de(u);
    }

    public Usuario registrar(String email, String senha, String nome, String role) {
        UsuarioResponse u = stub.withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .registrar(RegistrarRequest.newBuilder()
                        .setEmail(email).setSenha(senha).setNome(nome)
                        .setRole(role == null ? "" : role).build());
        return Usuario.de(u);
    }

    public void trocarSenha(String email, String senhaAtual, String novaSenha) {
        stub.withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .trocarSenha(TrocarSenhaRequest.newBuilder()
                        .setEmail(email).setSenhaAtual(senhaAtual).setNovaSenha(novaSenha).build());
    }

    public String solicitarReset(String email) {
        return stub.withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .solicitarReset(SolicitarResetRequest.newBuilder().setEmail(email).build())
                .getToken();
    }

    public void redefinirSenha(String token, String novaSenha) {
        stub.withDeadlineAfter(DEADLINE_MS, TimeUnit.MILLISECONDS)
                .redefinirSenha(RedefinirSenhaRequest.newBuilder()
                        .setToken(token).setNovaSenha(novaSenha).build());
    }

    public record Usuario(String id, String email, String nome, String role) {
        static Usuario de(UsuarioResponse u) {
            return new Usuario(u.getId(), u.getEmail(), u.getNome(), u.getRole());
        }
    }
}
