package br.com.uniamerica.sgd.entity;

import java.util.List;

/** Andamento do pedido do grupo. */
public enum StatusGrupo {
    AGUARDANDO_ADMIN,
    AGUARDANDO_DEMANDANTE,
    CONFIRMADO,
    RECUSADO_ADMIN,
    RECUSADO_DEMANDANTE,
    EXPIRADO;

    /** Status que prendem os alunos ao grupo. */
    public static final List<StatusGrupo> ATIVOS = List.of(AGUARDANDO_ADMIN, AGUARDANDO_DEMANDANTE, CONFIRMADO);
}
