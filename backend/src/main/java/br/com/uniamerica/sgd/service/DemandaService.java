package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.DemandaRequest;
import br.com.uniamerica.sgd.dto.DemandaResponse;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class DemandaService {

    static final String MENSAGEM_TITULO_REPETIDO = "Já existe uma demanda com este título para a empresa";
    static final String MENSAGEM_SITUACAO_DE_GRUPO =
            "Esta situação é controlada pelo pedido do grupo e não pode ser alterada pelo formulário";

    static final String MENSAGEM_EMPRESA_NAO_APROVADA = "A empresa não está aprovada pela coordenação";

    private final DemandaRepository demandaRepository;
    private final EmpresaRepository empresaRepository;

    @Transactional
    public DemandaResponse criar(DemandaRequest request) {
        log.info("Criando demanda '{}' para a empresa {}", request.titulo(), request.empresaId());

        Empresa empresa = buscarEmpresa(request.empresaId());
        exigirEmpresaAprovada(empresa);

        // RN-02: título único dentro da mesma empresa
        if (demandaRepository.existsByTituloIgnoreCaseAndEmpresaId(request.titulo(), request.empresaId())) {
            log.warn("Título '{}' repetido na empresa {}", request.titulo(), request.empresaId());
            throw new ConflitoException(MENSAGEM_TITULO_REPETIDO);
        }

        if (request.situacao() != null && request.situacao().controladaPorGrupo()) {
            throw new RegraNegocioException(MENSAGEM_SITUACAO_DE_GRUPO);
        }

        Demanda demanda = new Demanda();
        preencher(demanda, request, empresa);
        demanda.setSituacao(request.situacao() != null ? request.situacao() : SituacaoDemanda.DISPONIVEL);

        Demanda salva = demandaRepository.save(demanda);
        log.info("Demanda {} criada", salva.getId());
        return DemandaResponse.from(salva);
    }

    @Transactional
    public DemandaResponse atualizar(Long id, DemandaRequest request) {
        log.info("Atualizando demanda {}", id);

        Demanda demanda = demandaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda não encontrada: " + id));

        // RN-03
        if (demanda.getSituacao() == SituacaoDemanda.ENCERRADA) {
            throw new RegraNegocioException("Demanda encerrada não pode ser editada");
        }

        // RN-04: a edição precisa dizer qual versão leu; versão diferente da atual = outra pessoa salvou antes
        if (request.versao() == null) {
            throw new RegraNegocioException("A versão da demanda é obrigatória na edição");
        }
        if (!Objects.equals(request.versao(), demanda.getVersao())) {
            throw new ObjectOptimisticLockingFailureException(Demanda.class, id);
        }

        Empresa empresa = buscarEmpresa(request.empresaId());
        // trocar a demanda de empresa só para uma aprovada; manter a mesma empresa sempre pode
        if (!empresa.getId().equals(demanda.getEmpresa().getId())) {
            exigirEmpresaAprovada(empresa);
        }

        // RN-02: o novo título não pode repetir o de outra demanda da mesma empresa
        if (demandaRepository.existsByTituloIgnoreCaseAndEmpresaIdAndIdNot(request.titulo(), request.empresaId(), id)) {
            log.warn("Título '{}' repetido na empresa {}", request.titulo(), request.empresaId());
            throw new ConflitoException(MENSAGEM_TITULO_REPETIDO);
        }

        // EM_ANALISE, RESERVADA e ATRIBUIDA só mudam pelo fluxo de grupos (GrupoService).
        // Exceção: a demanda em andamento (ATRIBUIDA) pode ser ENCERRADA quando o projeto termina;
        // o grupo continua CONFIRMADO, então os alunos seguem sem poder pegar outra demanda.
        boolean mudouSituacao = request.situacao() != null && request.situacao() != demanda.getSituacao();
        boolean encerrandoProjeto = demanda.getSituacao() == SituacaoDemanda.ATRIBUIDA
                && request.situacao() == SituacaoDemanda.ENCERRADA;
        if (mudouSituacao && !encerrandoProjeto
                && (demanda.getSituacao().controladaPorGrupo() || request.situacao().controladaPorGrupo())) {
            throw new RegraNegocioException(MENSAGEM_SITUACAO_DE_GRUPO);
        }

        preencher(demanda, request, empresa);
        if (mudouSituacao) {
            demanda.setSituacao(request.situacao());
        }

        Demanda salva = demandaRepository.save(demanda);
        // RN-04: grava agora (e não só no fim da transação) para o @Version já ter sido incrementado
        // e a resposta devolver a versão nova; sem isso o front recebia a versão antiga e a próxima
        // edição dava 409 sem ninguém ter mexido. Se outra edição gravou antes, o flush lança
        // ObjectOptimisticLockingFailureException, que o GlobalExceptionHandler responde com 409.
        demandaRepository.flush();
        log.info("Demanda {} atualizada para a versão {}", salva.getId(), salva.getVersao());
        return DemandaResponse.from(salva);
    }

    @Transactional(readOnly = true)
    public Page<DemandaResponse> listar(String titulo, SituacaoDemanda situacao, Long empresaId, Pageable pageable) {
        log.info("Listando demandas (título='{}', situação={}, empresa={})", titulo, situacao, empresaId);
        return demandaRepository.findAll(filtrar(titulo, situacao, empresaId), pageable)
                .map(DemandaResponse::from);
    }

    @Transactional(readOnly = true)
    public DemandaResponse buscarPorId(Long id) {
        return buscarPorId(id, null);
    }

    /** Com {@code somenteDaEmpresa}, a demanda de outra empresa responde como inexistente (404). */
    @Transactional(readOnly = true)
    public DemandaResponse buscarPorId(Long id, Long somenteDaEmpresa) {
        log.info("Buscando demanda {}", id);
        Demanda demanda = demandaRepository.findById(id)
                .filter(d -> somenteDaEmpresa == null || somenteDaEmpresa.equals(d.getEmpresa().getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda não encontrada: " + id));
        return DemandaResponse.from(demanda);
    }

    @Transactional
    public void excluir(Long id) {
        log.info("Excluindo demanda {}", id);
        Demanda demanda = demandaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda não encontrada: " + id));
        demandaRepository.delete(demanda);
        log.info("Demanda {} excluída", id);
    }

    // cada filtro só entra na consulta se foi informado
    private Specification<Demanda> filtrar(String titulo, SituacaoDemanda situacao, Long empresaId) {
        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (titulo != null && !titulo.isBlank()) {
                predicados.add(cb.like(cb.lower(root.get("titulo")), "%" + titulo.trim().toLowerCase() + "%"));
            }
            if (situacao != null) {
                predicados.add(cb.equal(root.get("situacao"), situacao));
            }
            if (empresaId != null) {
                predicados.add(cb.equal(root.get("empresa").get("id"), empresaId));
            }
            return cb.and(predicados.toArray(new Predicate[0]));
        };
    }

    private Empresa buscarEmpresa(Long empresaId) {
        return empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada: " + empresaId));
    }

    private static void exigirEmpresaAprovada(Empresa empresa) {
        if (empresa.getStatus() != StatusEmpresa.APROVADA) {
            throw new RegraNegocioException(MENSAGEM_EMPRESA_NAO_APROVADA);
        }
    }

    private void preencher(Demanda demanda, DemandaRequest request, Empresa empresa) {
        demanda.setTitulo(request.titulo());
        demanda.setDescricao(request.descricao());
        demanda.setTecnologias(request.tecnologias());
        demanda.setEmpresa(empresa);
    }
}
