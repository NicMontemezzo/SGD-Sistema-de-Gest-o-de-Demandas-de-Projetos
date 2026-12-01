package br.com.uniamerica.sgd.entity;

/** RN-03. EM_ANALISE, RESERVADA e ATRIBUIDA são do fluxo de grupos. */
public enum SituacaoDemanda {
    DISPONIVEL,
    EM_ANALISE,
    RESERVADA,
    ATRIBUIDA,
    ENCERRADA;

    /** Situações do fluxo de grupos. */
    public boolean controladaPorGrupo() {
        return this == EM_ANALISE || this == RESERVADA || this == ATRIBUIDA;
    }
}
