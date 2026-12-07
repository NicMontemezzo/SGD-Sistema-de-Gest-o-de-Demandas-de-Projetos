package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.entity.StatusGrupo;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Resumo da tela inicial. O que vem preenchido depende do perfil:
 * ADMIN vê tudo, EMPRESA só o das suas demandas e ALUNO só as demandas.
 */
public record PainelResponse(
        Map<SituacaoDemanda, Long> demandasPorSituacao,
        Map<StatusGrupo, Long> gruposPorStatus,
        Map<StatusEmpresa, Long> empresasPorStatus,
        long alunosEmGrupos,
        List<PrazoPendente> proximosPrazos
) {

    /** Grupo aprovado pela coordenação que espera a resposta do demandante. */
    public record PrazoPendente(
            Long grupoId,
            String grupoNome,
            String demandaTitulo,
            String empresaNome,
            Instant prazoConfirmacao
    ) {
        public static PrazoPendente from(Grupo g) {
            return new PrazoPendente(
                    g.getId(), g.getNome(),
                    g.getDemanda().getTitulo(), g.getDemanda().getEmpresa().getNome(),
                    g.getPrazoConfirmacao());
        }
    }
}
