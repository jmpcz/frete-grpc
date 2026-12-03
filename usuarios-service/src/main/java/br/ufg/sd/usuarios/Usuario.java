package br.ufg.sd.usuarios;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String role;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "reset_token")
    private String resetToken;

    @Column(name = "reset_expira_em")
    private Instant resetExpiraEm;

    protected Usuario() {
    }

    public Usuario(String email, String senhaHash, String nome, String role) {
        this.email = email;
        this.senhaHash = senhaHash;
        this.nome = nome;
        this.role = role;
        this.criadoEm = Instant.now();
    }

    public void trocarSenha(String novoHash) {
        this.senhaHash = novoHash;
    }

    public void prepararReset(String token, Instant expiraEm) {
        this.resetToken = token;
        this.resetExpiraEm = expiraEm;
    }

    public void consumirReset(String novoHash) {
        this.senhaHash = novoHash;
        this.resetToken = null;
        this.resetExpiraEm = null;
    }

    public Instant getResetExpiraEm() {
        return resetExpiraEm;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public String getNome() {
        return nome;
    }

    public String getRole() {
        return role;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
