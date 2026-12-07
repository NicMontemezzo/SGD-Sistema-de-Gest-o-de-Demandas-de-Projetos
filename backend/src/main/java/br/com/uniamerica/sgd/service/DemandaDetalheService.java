package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.DemandaDetalheResponse;
import br.com.uniamerica.sgd.dto.DemandaDetalheResponse.ContatoEmpresa;
import br.com.uniamerica.sgd.dto.DemandaResponse;
import br.com.uniamerica.sgd.dto.GrupoResponse;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DemandaDetalheService {

    private final DemandaRepository demandaRepository;
    private final GrupoRepository grupoRepository;

    /**
     * @param admin     o usuário é da coordenação
     * @param empresaId id da empresa logada, ou null se não for empresa (empresa só vê as suas demandas: 404 nas outras)
     * @param login     login do usuário logado (usado para saber se o aluno é do grupo)
     */
    @Transactional(readOnly = true)
    public DemandaDetalheResponse detalhar(Long id, boolean admin, Long empresaId, String login) {
        log.info("Detalhando a demanda {} (admin={}, empresa={})", id, admin, empresaId);

        Demanda demanda = demandaRepository.findById(id)
                .filter(d -> empresaId == null || empresaId.equals(d.getEmpresa().getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda não encontrada: " + id));

        List<Grupo> grupos = grupoRepository.findByDemandaIdOrderByCriadoEmDesc(id);
        Grupo ativo = grupos.stream()
                .filter(g -> StatusGrupo.ATIVOS.contains(g.getStatus()))
                .findFirst()
                .orElse(null);
        DemandaResponse resposta = DemandaResponse.from(demanda);

        // coordenação e empresa dona: visão completa
        if (admin || empresaId != null) {
            return new DemandaDetalheResponse(
                    resposta,
                    ativo == null ? null : GrupoResponse.from(ativo),
                    grupos.stream().map(GrupoResponse::from).toList(),
                    false,
                    contato(demanda.getEmpresa()));
        }

        // aluno: só enxerga o grupo se for dele; o contato só depois de confirmado
        boolean doAluno = ativo != null && pertence(ativo, login);
        boolean confirmado = doAluno && ativo.getStatus() == StatusGrupo.CONFIRMADO;
        return new DemandaDetalheResponse(
                resposta,
                doAluno ? GrupoResponse.from(ativo) : null,
                List.of(),
                doAluno,
                confirmado ? contato(demanda.getEmpresa()) : null);
    }

    private static boolean pertence(Grupo grupo, String login) {
        return login != null
                && (login.equalsIgnoreCase(grupo.getLiderLogin())
                || grupo.getMembros().stream().anyMatch(m -> login.equalsIgnoreCase(m.getLogin())));
    }

    private static ContatoEmpresa contato(Empresa empresa) {
        return new ContatoEmpresa(empresa.getResponsavel(), empresa.getEmail(), empresa.getTelefone());
    }
}
