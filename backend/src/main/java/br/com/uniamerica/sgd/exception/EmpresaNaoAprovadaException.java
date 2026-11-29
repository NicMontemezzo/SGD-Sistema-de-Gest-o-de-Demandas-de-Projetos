package br.com.uniamerica.sgd.exception;

/**
 * A empresa existe e a senha confere, mas o cadastro não está APROVADO
 * (em análise, reprovado ou desativado). Responde 403.
 */
public class EmpresaNaoAprovadaException extends RuntimeException {

    public EmpresaNaoAprovadaException(String message) {
        super(message);
    }
}
