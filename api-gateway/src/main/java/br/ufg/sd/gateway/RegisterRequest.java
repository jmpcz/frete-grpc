package br.ufg.sd.gateway;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, message = "deve ter ao menos 6 caracteres") String senha,
        @NotBlank String nome,
        @Pattern(regexp = "ADMIN|USER|", message = "deve ser ADMIN ou USER") String role) {
}
