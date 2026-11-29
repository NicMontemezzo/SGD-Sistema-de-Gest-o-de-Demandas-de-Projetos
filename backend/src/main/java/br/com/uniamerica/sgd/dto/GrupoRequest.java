package br.com.uniamerica.sgd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Pedido do líder: a demanda escolhida, o nome do grupo e os logins dos colegas (sem o próprio líder). */
public record GrupoRequest(
        @NotNull(message = "A demanda é obrigatória")
        Long demandaId,

        @NotBlank(message = "O nome do grupo é obrigatório")
        @Size(min = 3, max = 80, message = "O nome do grupo deve ter entre 3 e 80 caracteres")
        String nome,

        @NotNull(message = "Selecione os colegas do grupo")
        @Size(min = 1, max = 4, message = "Selecione de 1 a 4 colegas")
        List<@NotBlank(message = "Login de aluno inválido") String> membros
) {
}
