package br.com.uniamerica.sgd.client;

import br.com.uniamerica.sgd.entity.Perfil;

/** Usuário autenticado pela API da faculdade. */
public record UsuarioFaculdade(String login, String nome, Perfil perfil) {
}
