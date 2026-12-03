package br.ufg.sd.gateway;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlterarSenhaRequest(
        @NotBlank String senhaAtual,
        @NotBlank @Size(min = 6, message = "deve ter ao menos 6 caracteres") String novaSenha) {
}
