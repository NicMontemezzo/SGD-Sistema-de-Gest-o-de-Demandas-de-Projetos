package br.com.uniamerica.sgd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motivo da reprovação (a empresa vê ao tentar entrar) ou da desativação (só a coordenação vê). */
public record MotivoRequest(
        @NotBlank(message = "Informe o motivo")
        @Size(min = 5, max = 500, message = "O motivo deve ter entre 5 e 500 caracteres")
        String motivo
) {
}
