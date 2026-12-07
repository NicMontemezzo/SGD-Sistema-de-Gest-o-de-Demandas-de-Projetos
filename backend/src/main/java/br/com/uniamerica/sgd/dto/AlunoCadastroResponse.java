package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Aluno;
import br.com.uniamerica.sgd.entity.Curso;

import java.time.Instant;

public record AlunoCadastroResponse(
        Long id,
        String login,
        String nome,
        Curso curso,
        Instant criadoEm,
        Long versao
) {
    public static AlunoCadastroResponse from(Aluno a) {
        return new AlunoCadastroResponse(a.getId(), a.getLogin(), a.getNome(), a.getCurso(), a.getCriadoEm(),
                a.getVersao());
    }
}
