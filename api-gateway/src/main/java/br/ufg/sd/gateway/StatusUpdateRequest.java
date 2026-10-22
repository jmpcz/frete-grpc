package br.ufg.sd.gateway;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record StatusUpdateRequest(
        @NotBlank @Pattern(regexp = "ENVIADO|ENTREGUE|CANCELADO",
                message = "deve ser ENVIADO, ENTREGUE ou CANCELADO") String status) {
}
