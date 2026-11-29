package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.StatusGrupo;

import java.time.Instant;
import java.util.List;

public record GrupoResponse(
        Long id,
        String nome,
        Long demandaId,
        String demandaTitulo,
        String empresaNome,
        String liderLogin,
        String liderNome,
        List<AlunoResponse> membros,
        StatusGrupo status,
        Instant prazoConfirmacao,
        Instant criadoEm
) {
    public static GrupoResponse from(Grupo g) {
        return new GrupoResponse(
                g.getId(), g.getNome(),
                g.getDemanda().getId(), g.getDemanda().getTitulo(), g.getDemanda().getEmpresa().getNome(),
                g.getLiderLogin(), g.getLiderNome(),
                g.getMembros().stream().map(m -> new AlunoResponse(m.getLogin(), m.getNome(), false)).toList(),
                g.getStatus(), g.getPrazoConfirmacao(), g.getCriadoEm());
    }
}
