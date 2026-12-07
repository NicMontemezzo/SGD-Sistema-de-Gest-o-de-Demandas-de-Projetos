package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Curso;

/** Curso do aluno logado; null se a coordenação ainda não cadastrou. */
public record MeuCursoResponse(Curso curso) {
}
