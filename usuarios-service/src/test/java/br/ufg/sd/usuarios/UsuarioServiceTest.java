package br.ufg.sd.usuarios;

import br.ufg.sd.usuarios.v1.AutenticarRequest;
import br.ufg.sd.usuarios.v1.RegistrarRequest;
import br.ufg.sd.usuarios.v1.UsuarioResponse;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class UsuarioServiceTest {

    @Autowired
    private UsuarioGrpcService servico;

    @Autowired
    private UsuarioRepository repositorio;

    @BeforeEach
    void limpar() {
        repositorio.deleteAll();
    }

    @Test
    void registrarGravaComSenhaHasheada() {
        Captura<UsuarioResponse> c = new Captura<>();
        servico.registrar(registro("ana@teste.com", "segredo123", "Ana", "USER"), c);

        assertEquals("ana@teste.com", c.valor.getEmail());
        assertEquals("USER", c.valor.getRole());
        // a senha nunca e devolvida e e armazenada como hash (diferente do texto)
        assertNotEquals("segredo123", repositorio.findByEmail("ana@teste.com").orElseThrow().getSenhaHash());
    }

    @Test
    void autenticarComSenhaCertaFunciona() {
        servico.registrar(registro("bob@teste.com", "minhasenha", "Bob", "USER"), new Captura<>());

        Captura<UsuarioResponse> c = new Captura<>();
        servico.autenticar(AutenticarRequest.newBuilder()
                .setEmail("bob@teste.com").setSenha("minhasenha").build(), c);

        assertTrue(c.erros.isEmpty());
        assertEquals("bob@teste.com", c.valor.getEmail());
    }

    @Test
    void autenticarComSenhaErradaFalha() {
        servico.registrar(registro("carol@teste.com", "certa", "Carol", "USER"), new Captura<>());

        Captura<UsuarioResponse> c = new Captura<>();
        servico.autenticar(AutenticarRequest.newBuilder()
                .setEmail("carol@teste.com").setSenha("errada").build(), c);

        assertFalse(c.erros.isEmpty());
    }

    @Test
    void emailDuplicadoFalha() {
        servico.registrar(registro("dup@teste.com", "s1", "Dup", "USER"), new Captura<>());

        Captura<UsuarioResponse> c = new Captura<>();
        servico.registrar(registro("dup@teste.com", "s2", "Dup2", "USER"), c);

        assertFalse(c.erros.isEmpty());
    }

    private static RegistrarRequest registro(String email, String senha, String nome, String role) {
        return RegistrarRequest.newBuilder()
                .setEmail(email).setSenha(senha).setNome(nome).setRole(role).build();
    }

    private static final class Captura<T> implements StreamObserver<T> {
        private T valor;
        private final List<Throwable> erros = new ArrayList<>();

        @Override
        public void onNext(T value) {
            this.valor = value;
        }

        @Override
        public void onError(Throwable t) {
            erros.add(t);
        }

        @Override
        public void onCompleted() {
        }
    }
}
