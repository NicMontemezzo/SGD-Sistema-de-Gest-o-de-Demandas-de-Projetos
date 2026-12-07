package br.com.uniamerica.sgd.dto;

import java.util.List;

/**
 * Página de uma demanda. O que vem preenchido depende do perfil:
 * ADMIN e EMPRESA (dona da demanda) veem tudo; o ALUNO só vê o grupo se for dele.
 */
public record DemandaDetalheResponse(
        DemandaResponse demanda,
        /** Grupo com pedido ativo (em análise, aguardando o demandante ou confirmado); null se não houver. */
        GrupoResponse grupoResponsavel,
        /** Todos os pedidos já feitos para a demanda, do mais recente ao mais antigo (vazio para o aluno). */
        List<GrupoResponse> historico,
        /** O usuário logado faz parte do grupoResponsavel. */
        boolean grupoDoUsuario,
        /** Contato do demandante; null quando o perfil ainda não pode vê-lo. */
        ContatoEmpresa contatoEmpresa
) {

    public record ContatoEmpresa(String responsavel, String email, String telefone) {
    }
}
