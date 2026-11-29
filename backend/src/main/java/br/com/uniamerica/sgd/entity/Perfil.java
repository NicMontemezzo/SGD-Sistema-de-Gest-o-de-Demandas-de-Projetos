package br.com.uniamerica.sgd.entity;

/**
 * Perfil do usuário, gravado no token JWT (RN-05).
 * ADMIN e ALUNO vêm da API da faculdade; EMPRESA é a empresa cadastrada e aprovada no próprio SGD.
 */
public enum Perfil {
    ADMIN,
    ALUNO,
    EMPRESA
}
