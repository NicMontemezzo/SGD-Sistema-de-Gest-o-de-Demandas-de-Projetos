package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.DemandaRequest;
import br.com.uniamerica.sgd.dto.DemandaResponse;
import br.com.uniamerica.sgd.entity.Curso;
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
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class DemandaService {

    static final String MENSAGEM_TITULO_REPETIDO = "Já existe uma demanda com este título para a empresa";
    static final String MENSAGEM_SITUACAO_DE_GRUPO =
            "Esta situação é controlada pelo pedido do grupo e não pode ser alterada pelo formulário";

    static final String MENSAGEM_EMPRESA_NAO_APROVADA = "A empresa não está aprovada pela coordenação";
    static final String MENSAGEM_EMPRESA_OBRIGATORIA = "A empresa é obrigatória";

    private final DemandaRepository demandaRepository;
    private final EmpresaRepository empresaRepository;

    /** Cadastro pela coordenação (ADMIN): a empresa vem do formulário. */
    @Transactional
    public DemandaResponse criar(DemandaRequest request) {
        return criar(request, null);
    }

    /**
     * Com {@code empresaLogadaId}, é a própria EMPRESA cadastrando: a demanda é sempre dela (o empresaId do
     * corpo é ignorado), entra DISPONIVEL na lista e fica marcada como criada pela empresa.
     */
    @Transactional
    public DemandaResponse criar(DemandaRequest request, Long empresaLogadaId) {
        boolean pelaEmpresa = empresaLogadaId != null;
        Long empresaId = pelaEmpresa ? empresaLogadaId : request.empresaId();
        log.info("Criando demanda '{}' para a empresa {} (pela empresa: {})", request.titulo(), empresaId, pelaEmpresa);

        Empresa empresa = buscarEmpresa(empresaId);
        exigirEmpresaAprovada(empresa);

        // RN-02: título único dentro da mesma empresa
        if (demandaRepository.existsByTituloIgnoreCaseAndEmpresaId(request.titulo(), empresaId)) {
            log.warn("Título '{}' repetido na empresa {}", request.titulo(), empresaId);
            throw new ConflitoException(MENSAGEM_TITULO_REPETIDO);
        }

        // a empresa não escolhe a situação: a demanda dela vai direto para a lista como disponível
        SituacaoDemanda situacao = pelaEmpresa || request.situacao() == null
                ? SituacaoDemanda.DISPONIVEL : request.situacao();
        if (situacao.controladaPorGrupo()) {
            throw new RegraNegocioException(MENSAGEM_SITUACAO_DE_GRUPO);
        }

        Demanda demanda = new Demanda();
        preencher(demanda, request, empresa);
        demanda.setSituacao(situacao);
        demanda.setCriadaPelaEmpresa(pelaEmpresa);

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

        // RN-04: versão obrigatória e igual à atual
        if (request.versao() == null) {
            throw new RegraNegocioException("A versão da demanda é obrigatória na edição");
        }
        if (!Objects.equals(request.versao(), demanda.getVersao())) {
            throw new ObjectOptimisticLockingFailureException(Demanda.class, id);
        }

        Empresa empresa = buscarEmpresa(request.empresaId());
        // trocar de empresa: só para uma aprovada
        if (!empresa.getId().equals(demanda.getEmpresa().getId())) {
            exigirEmpresaAprovada(empresa);
        }

        // RN-02
        if (demandaRepository.existsByTituloIgnoreCaseAndEmpresaIdAndIdNot(request.titulo(), request.empresaId(), id)) {
            log.warn("Título '{}' repetido na empresa {}", request.titulo(), request.empresaId());
            throw new ConflitoException(MENSAGEM_TITULO_REPETIDO);
        }

        // situações de grupo não mudam pelo formulário, exceto ATRIBUIDA → ENCERRADA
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
        // RN-04: flush para devolver a versão nova (409 se outra edição gravou antes)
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

    /**
     * Lista do aluno: só as demandas marcadas com o curso dele. Com {@code curso} null (aluno ainda sem
     * cadastro na coordenação) não vem nenhuma.
     */
    @Transactional(readOnly = true)
    public Page<DemandaResponse> listarDoCurso(String titulo, SituacaoDemanda situacao, Long empresaId, Curso curso,
                                               Pageable pageable) {
        log.info("Listando demandas do curso {} (título='{}', situação={}, empresa={})", curso, titulo, situacao,
                empresaId);
        Specification<Demanda> doCurso = (root, query, cb) -> curso == null
                ? cb.disjunction()
                : cb.isMember(curso, root.<Set<Curso>>get("cursos"));
        return demandaRepository.findAll(filtrar(titulo, situacao, empresaId).and(doCurso), pageable)
                .map(DemandaResponse::from);
    }

    @Transactional(readOnly = true)
    public DemandaResponse buscarPorId(Long id) {
        return buscarPorId(id, null);
    }

    /** Com somenteDaEmpresa, demanda de outra empresa dá 404. */
    @Transactional(readOnly = true)
    public DemandaResponse buscarPorId(Long id, Long somenteDaEmpresa) {
        return buscarPorId(id, somenteDaEmpresa, null);
    }

    /** Com somenteDoCurso (aluno logado), demanda de outro curso dá 404. */
    @Transactional(readOnly = true)
    public DemandaResponse buscarPorId(Long id, Long somenteDaEmpresa, Curso somenteDoCurso) {
        log.info("Buscando demanda {}", id);
        Demanda demanda = demandaRepository.findById(id)
                .filter(d -> somenteDaEmpresa == null || somenteDaEmpresa.equals(d.getEmpresa().getId()))
                .filter(d -> somenteDoCurso == null || d.getCursos().contains(somenteDoCurso))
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

    // só os filtros informados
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
        if (empresaId == null) {
            throw new RegraNegocioException(MENSAGEM_EMPRESA_OBRIGATORIA);
        }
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
        demanda.setTipoInstituicao(request.tipoInstituicao());
        demanda.setCidade(aparar(request.cidade()));
        demanda.setResponsavelNome(aparar(request.responsavelNome()));
        demanda.setResponsavelEmail(request.responsavelEmail() == null ? null
                : request.responsavelEmail().trim().toLowerCase());
        demanda.setResponsavelWhatsapp(aparar(request.responsavelWhatsapp()));
        // troca o conteúdo (não a coleção) para o Hibernate só gravar o que mudou
        demanda.getCursos().clear();
        if (request.cursos() != null) {
            demanda.getCursos().addAll(request.cursos());
        }
        demanda.setQuantidadeGrupos(request.quantidadeGrupos());
        demanda.setResultadosEsperados(request.resultadosEsperados());
        demanda.setImpacto(request.impacto());
        demanda.setExpectativaPrazo(aparar(request.expectativaPrazo()));
    }

    private static String aparar(String texto) {
        return texto == null ? null : texto.trim();
    }
}
