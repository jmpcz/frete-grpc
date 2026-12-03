package br.ufg.sd.usuarios;

import br.ufg.sd.usuarios.v1.AutenticarRequest;
import br.ufg.sd.usuarios.v1.BuscarRequest;
import br.ufg.sd.usuarios.v1.RedefinirSenhaRequest;
import br.ufg.sd.usuarios.v1.RegistrarRequest;
import br.ufg.sd.usuarios.v1.ResetTokenResponse;
import br.ufg.sd.usuarios.v1.SolicitarResetRequest;
import br.ufg.sd.usuarios.v1.TrocarSenhaRequest;
import br.ufg.sd.usuarios.v1.UsuarioResponse;
import br.ufg.sd.usuarios.v1.UsuariosGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

@Service
public class UsuarioGrpcService extends UsuariosGrpc.UsuariosImplBase {

    private static final Logger log = Logger.getLogger(UsuarioGrpcService.class.getName());
    private static final Set<String> ROLES = Set.of("ADMIN", "USER");

    private final UsuarioRepository repositorio;
    private final BCryptPasswordEncoder encoder;

    public UsuarioGrpcService(UsuarioRepository repositorio, BCryptPasswordEncoder encoder) {
        this.repositorio = repositorio;
        this.encoder = encoder;
    }

    @Override
    public void registrar(RegistrarRequest req, StreamObserver<UsuarioResponse> observer) {
        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();
        if (email.isBlank() || req.getSenha().isBlank() || req.getNome().isBlank()) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("email, senha e nome sao obrigatorios").asRuntimeException());
            return;
        }
        String role = req.getRole() == null || req.getRole().isBlank() ? "USER" : req.getRole().toUpperCase();
        if (!ROLES.contains(role)) {
            observer.onError(Status.INVALID_ARGUMENT.withDescription("role deve ser ADMIN ou USER").asRuntimeException());
            return;
        }
        if (repositorio.existsByEmail(email)) {
            observer.onError(Status.ALREADY_EXISTS.withDescription("email ja cadastrado").asRuntimeException());
            return;
        }

        Usuario salvo = repositorio.save(new Usuario(email, encoder.encode(req.getSenha()), req.getNome(), role));
        log.info("Usuario registrado: " + salvo.getEmail() + " (" + salvo.getRole() + ")");
        observer.onNext(paraResposta(salvo));
        observer.onCompleted();
    }

    @Override
    public void autenticar(AutenticarRequest req, StreamObserver<UsuarioResponse> observer) {
        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();
        Optional<Usuario> encontrado = repositorio.findByEmail(email);
        if (encontrado.isEmpty() || !encoder.matches(req.getSenha(), encontrado.get().getSenhaHash())) {
            observer.onError(Status.UNAUTHENTICATED.withDescription("Credenciais invalidas").asRuntimeException());
            return;
        }
        observer.onNext(paraResposta(encontrado.get()));
        observer.onCompleted();
    }

    @Override
    public void buscar(BuscarRequest req, StreamObserver<UsuarioResponse> observer) {
        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();
        Optional<Usuario> encontrado = repositorio.findByEmail(email);
        if (encontrado.isEmpty()) {
            observer.onError(Status.NOT_FOUND.withDescription("Usuario nao encontrado").asRuntimeException());
            return;
        }
        observer.onNext(paraResposta(encontrado.get()));
        observer.onCompleted();
    }

    @Override
    public void trocarSenha(TrocarSenhaRequest req, StreamObserver<UsuarioResponse> observer) {
        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();
        Optional<Usuario> encontrado = repositorio.findByEmail(email);
        if (encontrado.isEmpty() || !encoder.matches(req.getSenhaAtual(), encontrado.get().getSenhaHash())) {
            observer.onError(Status.UNAUTHENTICATED.withDescription("Senha atual invalida").asRuntimeException());
            return;
        }
        if (req.getNovaSenha() == null || req.getNovaSenha().length() < 6) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("nova senha deve ter ao menos 6 caracteres").asRuntimeException());
            return;
        }
        Usuario u = encontrado.get();
        u.trocarSenha(encoder.encode(req.getNovaSenha()));
        repositorio.save(u);
        observer.onNext(paraResposta(u));
        observer.onCompleted();
    }

    @Override
    public void solicitarReset(SolicitarResetRequest req, StreamObserver<ResetTokenResponse> observer) {
        String email = req.getEmail() == null ? "" : req.getEmail().trim().toLowerCase();
        Optional<Usuario> encontrado = repositorio.findByEmail(email);
        if (encontrado.isEmpty()) {
            observer.onError(Status.NOT_FOUND.withDescription("E-mail nao encontrado").asRuntimeException());
            return;
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        Usuario u = encontrado.get();
        u.prepararReset(token, Instant.now().plus(30, ChronoUnit.MINUTES));
        repositorio.save(u);
        log.info("Reset de senha solicitado para " + email);
        // Em producao o token iria por e-mail; aqui e devolvido para o fluxo de demonstracao.
        observer.onNext(ResetTokenResponse.newBuilder().setToken(token).build());
        observer.onCompleted();
    }

    @Override
    public void redefinirSenha(RedefinirSenhaRequest req, StreamObserver<UsuarioResponse> observer) {
        Optional<Usuario> encontrado = repositorio.findByResetToken(req.getToken());
        if (encontrado.isEmpty() || encontrado.get().getResetExpiraEm() == null
                || encontrado.get().getResetExpiraEm().isBefore(Instant.now())) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("Token invalido ou expirado").asRuntimeException());
            return;
        }
        if (req.getNovaSenha() == null || req.getNovaSenha().length() < 6) {
            observer.onError(Status.INVALID_ARGUMENT
                    .withDescription("nova senha deve ter ao menos 6 caracteres").asRuntimeException());
            return;
        }
        Usuario u = encontrado.get();
        u.consumirReset(encoder.encode(req.getNovaSenha()));
        repositorio.save(u);
        observer.onNext(paraResposta(u));
        observer.onCompleted();
    }

    private static UsuarioResponse paraResposta(Usuario u) {
        return UsuarioResponse.newBuilder()
                .setId(u.getId().toString())
                .setEmail(u.getEmail())
                .setNome(u.getNome())
                .setRole(u.getRole())
                .setCriadoEm(u.getCriadoEm().toString())
                .build();
    }
}
