package br.ufg.sd.usuarios;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

/** Cria um admin inicial se o banco estiver vazio (credenciais por env, trocaveis). */
@Component
@Profile("!test")
public class SeedAdmin {

    private static final Logger log = Logger.getLogger(SeedAdmin.class.getName());

    private final UsuarioRepository repositorio;
    private final BCryptPasswordEncoder encoder;
    private final String email;
    private final String senha;
    private final String nome;

    public SeedAdmin(UsuarioRepository repositorio, BCryptPasswordEncoder encoder,
                     @Value("${usuarios.admin.email:admin@frete.local}") String email,
                     @Value("${usuarios.admin.senha:admin123}") String senha,
                     @Value("${usuarios.admin.nome:Administrador}") String nome) {
        this.repositorio = repositorio;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase();
        this.senha = senha;
        this.nome = nome;
    }

    @PostConstruct
    void seed() {
        if (repositorio.existsByEmail(email)) {
            return;
        }
        repositorio.save(new Usuario(email, encoder.encode(senha), nome, "ADMIN"));
        log.info("Admin inicial criado: " + email);
    }
}
