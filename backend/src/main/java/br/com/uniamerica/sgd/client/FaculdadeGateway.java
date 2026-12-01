package br.com.uniamerica.sgd.client;

import java.util.List;

/** Contrato com a API da faculdade: mock ou Feign, conforme o perfil. */
public interface FaculdadeGateway {

    /** Autentica na API da faculdade. */
    UsuarioFaculdade autenticar(String login, String senha);

    /** Alunos da faculdade. */
    List<UsuarioFaculdade> listarAlunos();
}
