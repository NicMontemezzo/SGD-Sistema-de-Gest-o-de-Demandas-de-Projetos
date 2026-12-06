package br.com.uniamerica.sgd.exception;

/** 403: empresa em análise, reprovada ou desativada. */
public class EmpresaNaoAprovadaException extends RuntimeException {

    public EmpresaNaoAprovadaException(String message) {
        super(message);
    }
}
