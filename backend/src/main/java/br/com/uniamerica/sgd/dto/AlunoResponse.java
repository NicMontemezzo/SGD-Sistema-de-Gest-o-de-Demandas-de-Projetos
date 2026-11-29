package br.com.uniamerica.sgd.dto;

/**
 * Aluno da faculdade.
 * @param emGrupo true se o aluno já está num grupo ativo (não pode ser escolhido para outro)
 */
public record AlunoResponse(String login, String nome, boolean emGrupo) {
}
