package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.AreaAtuacao;

public record AreaAtuacaoResponse(
        Long id,
        String nome,
        String descricao,
        Boolean ativo
) {
    public static AreaAtuacaoResponse from(AreaAtuacao areaAtuacao) {
        return new AreaAtuacaoResponse(
                areaAtuacao.getId(),
                areaAtuacao.getNome(),
                areaAtuacao.getDescricao(),
                areaAtuacao.getAtivo()
        );
    }
}