package br.com.uniamerica.sgd.exception;

/** 409: conflito com dados existentes. */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String message) {
        super(message);
    }

    public ConflitoException(String message, Throwable cause) {
        super(message, cause);
    }
}
