package br.com.uniamerica.sgd.entity;

/**
 * RN-03: toda demanda nasce DISPONIVEL; depois de ENCERRADA não pode mais ser editada.
 * EM_ANALISE, RESERVADA e ATRIBUIDA são controladas pelo fluxo de grupos ({@link Grupo}):
 * <ul>
 *   <li>EM_ANALISE: um líder de grupo escolheu a demanda e o ADMIN ainda não avaliou;</li>
 *   <li>RESERVADA: o ADMIN aprovou o grupo e está aguardando o demandante dentro do prazo;</li>
 *   <li>ATRIBUIDA: o demandante aceitou e a demanda ficou com o grupo ("Em andamento" na tela).</li>
 * </ul>
 * Pelo formulário, a única saída de uma situação de grupo é ATRIBUIDA → ENCERRADA (projeto concluído).
 */
public enum SituacaoDemanda {
    DISPONIVEL,
    EM_ANALISE,
    RESERVADA,
    ATRIBUIDA,
    ENCERRADA;

    /** Situações que só mudam pelo fluxo de grupos, nunca pelo formulário de edição. */
    public boolean controladaPorGrupo() {
        return this == EM_ANALISE || this == RESERVADA || this == ATRIBUIDA;
    }
}
