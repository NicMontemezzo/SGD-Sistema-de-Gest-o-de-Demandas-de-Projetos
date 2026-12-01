package br.com.uniamerica.sgd.dto;

/** emGrupo: já está num grupo ativo. */
public record AlunoResponse(String login, String nome, boolean emGrupo) {
}
