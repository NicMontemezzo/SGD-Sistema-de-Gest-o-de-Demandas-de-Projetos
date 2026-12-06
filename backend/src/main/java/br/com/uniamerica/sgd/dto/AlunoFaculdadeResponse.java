package br.com.uniamerica.sgd.dto;

/** Aluno da API da faculdade; cadastrado: já tem curso no SGD. */
public record AlunoFaculdadeResponse(String login, String nome, boolean cadastrado) {
}
