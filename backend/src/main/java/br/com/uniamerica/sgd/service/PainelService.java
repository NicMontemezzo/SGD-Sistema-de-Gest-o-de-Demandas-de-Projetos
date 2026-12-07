package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.PainelResponse;
import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PainelService {

    private final DemandaRepository demandaRepository;
    private final GrupoRepository grupoRepository;
    private final EmpresaRepository empresaRepository;

    /**
     * @param admin     o usuário é da coordenação
     * @param empresaId id da empresa logada, ou null se não for empresa
     */
    @Transactional(readOnly = true)
    public PainelResponse resumo(boolean admin, Long empresaId) {
        boolean daEmpresa = empresaId != null;
        log.info("Montando o painel (admin={}, empresa={})", admin, empresaId);

        Map<SituacaoDemanda, Long> demandas = contagem(SituacaoDemanda.class,
                daEmpresa ? demandaRepository.contarPorSituacaoDaEmpresa(empresaId)
                          : demandaRepository.contarPorSituacao());

        // ALUNO: só as demandas
        if (!admin && !daEmpresa) {
            return new PainelResponse(demandas, Map.of(), Map.of(), 0, List.of());
        }

        Map<StatusGrupo, Long> grupos = contagem(StatusGrupo.class,
                daEmpresa ? grupoRepository.contarPorStatusDaEmpresa(empresaId)
                          : grupoRepository.contarPorStatus());

        List<Grupo> comPrazo = daEmpresa
                ? grupoRepository.findTop5ByStatusAndPrazoConfirmacaoNotNullAndDemandaEmpresaIdOrderByPrazoConfirmacaoAsc(
                        StatusGrupo.AGUARDANDO_DEMANDANTE, empresaId)
                : grupoRepository.findTop5ByStatusAndPrazoConfirmacaoNotNullOrderByPrazoConfirmacaoAsc(
                        StatusGrupo.AGUARDANDO_DEMANDANTE);
        List<PainelResponse.PrazoPendente> prazos = comPrazo.stream().map(PainelResponse.PrazoPendente::from).toList();

        // empresas e alunos: só a coordenação
        Map<StatusEmpresa, Long> empresas = Map.of();
        long alunosEmGrupos = 0;
        if (admin) {
            empresas = contagem(StatusEmpresa.class, empresaRepository.contarPorStatus());
            alunosEmGrupos = grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS).size();
        }
        return new PainelResponse(demandas, grupos, empresas, alunosEmGrupos, prazos);
    }

    /** Transforma as linhas (valor do enum, quantidade) em mapa, com 0 nos valores que não apareceram. */
    private static <E extends Enum<E>> Map<E, Long> contagem(Class<E> tipo, List<Object[]> linhas) {
        Map<E, Long> mapa = new EnumMap<>(tipo);
        for (E valor : tipo.getEnumConstants()) {
            mapa.put(valor, 0L);
        }
        for (Object[] linha : linhas) {
            mapa.put(tipo.cast(linha[0]), ((Number) linha[1]).longValue());
        }
        return mapa;
    }
}
