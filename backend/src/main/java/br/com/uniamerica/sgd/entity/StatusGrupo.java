package br.com.uniamerica.sgd.entity;

import java.util.List;

/**
 * Andamento do pedido de um grupo por uma demanda.
 * <pre>
 * AGUARDANDO_ADMIN --(ADMIN aprova + prazo)--> AGUARDANDO_DEMANDANTE --(demandante aceita)--> CONFIRMADO
 *        |                                            |
 *        +--(ADMIN recusa)--> RECUSADO_ADMIN          +--(demandante recusa)--> RECUSADO_DEMANDANTE
 *                                                     +--(prazo vence)--------> EXPIRADO
 * </pre>
 */
public enum StatusGrupo {
    AGUARDANDO_ADMIN,
    AGUARDANDO_DEMANDANTE,
    CONFIRMADO,
    RECUSADO_ADMIN,
    RECUSADO_DEMANDANTE,
    EXPIRADO;

    /** Enquanto o grupo está num destes status, seus alunos não podem escolher outra demanda. */
    public static final List<StatusGrupo> ATIVOS = List.of(AGUARDANDO_ADMIN, AGUARDANDO_DEMANDANTE, CONFIRMADO);
}
