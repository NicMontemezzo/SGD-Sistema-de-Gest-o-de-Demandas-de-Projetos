package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Curso;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro/edição do aluno pela coordenação (o nome vem da API da faculdade). */
public record AlunoCadastroRequest(
        @NotBlank(message = "O login do aluno é obrigatório")
        @Size(max = 100, message = "O login deve ter no máximo 100 caracteres")
        String login,

        @NotNull(message = "O curso é obrigatório")
        Curso curso,

        // obrigatório só na edição (controle de versão)
        Long versao
) {
}
