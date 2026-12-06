package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.client.FaculdadeGateway;
import br.com.uniamerica.sgd.client.UsuarioFaculdade;
import br.com.uniamerica.sgd.dto.AlunoResponse;
import br.com.uniamerica.sgd.dto.GrupoRequest;
import br.com.uniamerica.sgd.dto.GrupoResponse;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.MembroGrupo;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Fluxo de grupos: pedido do líder, aprovação do ADMIN e resposta do demandante. */
@Slf4j
@Service
@RequiredArgsConstructor
public class GrupoService {

    static final String MENSAGEM_DEMANDA_INDISPONIVEL = "Esta demanda já foi escolhida por outro grupo";
    static final String MENSAGEM_LIDER_EM_GRUPO = "Você já está em um grupo com uma demanda escolhida";
    static final String MENSAGEM_DEMANDA_DE_OUTRO_CURSO = "Esta demanda não é do seu curso";

    /** Status que a empresa vê. */
    private static final List<StatusGrupo> VISIVEIS_PARA_EMPRESA = List.of(
            StatusGrupo.AGUARDANDO_DEMANDANTE, StatusGrupo.CONFIRMADO,
            StatusGrupo.RECUSADO_DEMANDANTE, StatusGrupo.EXPIRADO);

    private final GrupoRepository grupoRepository;
    private final DemandaRepository demandaRepository;
    private final FaculdadeGateway faculdadeGateway;
    private final AlunoService alunoService;
    private final Clock clock;

    /** Colegas disponíveis (marca quem já está em grupo). */
    @Transactional(readOnly = true)
    public List<AlunoResponse> listarAlunos(String loginAtual) {
        Set<String> emGrupo = new HashSet<>(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS));
        return faculdadeGateway.listarAlunos().stream()
                .filter(aluno -> !aluno.login().equalsIgnoreCase(loginAtual))
                .map(aluno -> new AlunoResponse(aluno.login(), aluno.nome(), emGrupo.contains(aluno.login())))
                .toList();
    }

    @Transactional
    public GrupoResponse criar(GrupoRequest request, String loginLider) {
        log.info("Aluno '{}' pediu a demanda {} com o grupo '{}'", loginLider, request.demandaId(), request.nome());

        Demanda demanda = demandaRepository.findById(request.demandaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda não encontrada: " + request.demandaId()));
        if (demanda.getSituacao() != SituacaoDemanda.DISPONIVEL) {
            throw new ConflitoException(MENSAGEM_DEMANDA_INDISPONIVEL);
        }
        // o líder só pede demandas do curso dele (as mesmas que ele vê na lista)
        Optional<Curso> cursoLider = alunoService.cursoDoAluno(loginLider);
        if (cursoLider.isEmpty() || !demanda.getCursos().contains(cursoLider.get())) {
            throw new RegraNegocioException(MENSAGEM_DEMANDA_DE_OUTRO_CURSO);
        }

        // um grupo ativo por aluno
        Set<String> emGrupo = new HashSet<>(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS));
        if (emGrupo.contains(loginLider)) {
            throw new ConflitoException(MENSAGEM_LIDER_EM_GRUPO);
        }

        Map<String, UsuarioFaculdade> alunos = faculdadeGateway.listarAlunos().stream()
                .collect(Collectors.toMap(UsuarioFaculdade::login, Function.identity(), (a, b) -> a));

        Set<String> logins = new LinkedHashSet<>(request.membros());
        if (logins.size() != request.membros().size()) {
            throw new RegraNegocioException("Um colega foi selecionado mais de uma vez");
        }
        if (logins.contains(loginLider)) {
            throw new RegraNegocioException("O líder já faz parte do grupo; selecione apenas os colegas");
        }

        Grupo grupo = new Grupo();
        for (String login : logins) {
            UsuarioFaculdade aluno = alunos.get(login);
            if (aluno == null) {
                throw new RegraNegocioException("Aluno não encontrado: " + login);
            }
            if (emGrupo.contains(login)) {
                throw new ConflitoException(aluno.nome() + " já está em outro grupo");
            }
            grupo.getMembros().add(new MembroGrupo(aluno.login(), aluno.nome()));
        }

        UsuarioFaculdade lider = alunos.get(loginLider);
        grupo.setNome(request.nome().trim());
        grupo.setDemanda(demanda);
        grupo.setLiderLogin(loginLider);
        grupo.setLiderNome(lider != null ? lider.nome() : loginLider);
        grupo.setStatus(StatusGrupo.AGUARDANDO_ADMIN);
        grupo.setCriadoEm(agora());

        // demanda fica em análise
        demanda.setSituacao(SituacaoDemanda.EM_ANALISE);
        Grupo salvo = grupoRepository.save(grupo);
        // flush: dois líderes na mesma demanda → 409
        demandaRepository.flush();
        log.info("Grupo {} criado; demanda {} em análise", salvo.getId(), demanda.getId());
        return GrupoResponse.from(salvo);
    }

    /** Grupo mais recente do aluno. */
    @Transactional(readOnly = true)
    public Optional<GrupoResponse> buscarDoAluno(String login) {
        return grupoRepository.findDoAluno(login).stream().findFirst().map(GrupoResponse::from);
    }

    @Transactional(readOnly = true)
    public List<GrupoResponse> listar(List<StatusGrupo> status) {
        List<StatusGrupo> filtro = status == null || status.isEmpty() ? List.of(StatusGrupo.values()) : status;
        return grupoRepository.findByStatusInOrderByCriadoEmAsc(filtro).stream().map(GrupoResponse::from).toList();
    }

    /** Aprova o grupo e define o prazo do demandante. */
    @Transactional
    public GrupoResponse aprovar(Long id, int prazoMinutos) {
        Grupo grupo = buscar(id);
        exigirStatus(grupo, StatusGrupo.AGUARDANDO_ADMIN, "Este pedido já foi avaliado");

        grupo.setStatus(StatusGrupo.AGUARDANDO_DEMANDANTE);
        grupo.setPrazoConfirmacao(agora().plus(Duration.ofMinutes(prazoMinutos)));
        grupo.setAtualizadoEm(agora());
        grupo.getDemanda().setSituacao(SituacaoDemanda.RESERVADA);
        log.info("Grupo {} aprovado; demandante tem até {} para aceitar", id, grupo.getPrazoConfirmacao());
        return GrupoResponse.from(grupo);
    }

    /** Pedidos visíveis para a empresa. */
    @Transactional(readOnly = true)
    public List<GrupoResponse> listarDaEmpresa(Long empresaId) {
        return grupoRepository.findByDemandaEmpresaIdAndStatusInOrderByCriadoEmDesc(empresaId, VISIVEIS_PARA_EMPRESA)
                .stream().map(GrupoResponse::from).toList();
    }

    /** Aceite do demandante (ADMIN). */
    @Transactional
    public GrupoResponse confirmar(Long id) {
        return confirmar(id, null);
    }

    /** Aceite; com empresaId, só pedidos da empresa (senão 404). */
    @Transactional
    public GrupoResponse confirmar(Long id, Long empresaId) {
        Grupo grupo = buscar(id, empresaId);
        exigirStatus(grupo, StatusGrupo.AGUARDANDO_DEMANDANTE, "Este pedido não está aguardando o demandante");
        if (!agora().isBefore(grupo.getPrazoConfirmacao())) {
            throw new RegraNegocioException("O prazo para o demandante aceitar já terminou");
        }

        grupo.setStatus(StatusGrupo.CONFIRMADO);
        grupo.setAtualizadoEm(agora());
        grupo.getDemanda().setSituacao(SituacaoDemanda.ATRIBUIDA);
        log.info("Grupo {} confirmado na demanda {}", id, grupo.getDemanda().getId());
        return GrupoResponse.from(grupo);
    }

    /** Recusa e libera a demanda (ADMIN). */
    @Transactional
    public GrupoResponse recusar(Long id) {
        return recusar(id, null);
    }

    /** Recusa; a EMPRESA só depois da aprovação. */
    @Transactional
    public GrupoResponse recusar(Long id, Long empresaId) {
        Grupo grupo = buscar(id, empresaId);
        if (empresaId != null) {
            exigirStatus(grupo, StatusGrupo.AGUARDANDO_DEMANDANTE, "Este pedido não está aguardando a sua resposta");
        }
        StatusGrupo novo = switch (grupo.getStatus()) {
            case AGUARDANDO_ADMIN -> StatusGrupo.RECUSADO_ADMIN;
            case AGUARDANDO_DEMANDANTE -> StatusGrupo.RECUSADO_DEMANDANTE;
            default -> throw new RegraNegocioException("Este pedido já foi encerrado");
        };
        liberar(grupo, novo);
        log.info("Grupo {} recusado ({})", id, novo);
        return GrupoResponse.from(grupo);
    }

    /** Prazo vencido: libera a demanda. */
    @Scheduled(fixedDelayString = "${sgd.grupos.verificacao-prazo-ms:15000}")
    @Transactional
    public void expirarPrazosVencidos() {
        List<Grupo> vencidos = grupoRepository.findByStatusAndPrazoConfirmacaoBefore(
                StatusGrupo.AGUARDANDO_DEMANDANTE, agora());
        for (Grupo grupo : vencidos) {
            liberar(grupo, StatusGrupo.EXPIRADO);
            log.info("Prazo do grupo {} venceu; demanda {} disponível de novo", grupo.getId(),
                    grupo.getDemanda().getId());
        }
    }

    private void liberar(Grupo grupo, StatusGrupo status) {
        grupo.setStatus(status);
        grupo.setAtualizadoEm(agora());
        grupo.getDemanda().setSituacao(SituacaoDemanda.DISPONIVEL);
    }

    private Grupo buscar(Long id) {
        return buscar(id, null);
    }

    private Grupo buscar(Long id, Long somenteDaEmpresa) {
        return grupoRepository.findById(id)
                .filter(g -> somenteDaEmpresa == null || somenteDaEmpresa.equals(g.getDemanda().getEmpresa().getId()))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido de grupo não encontrado: " + id));
    }

    private static void exigirStatus(Grupo grupo, StatusGrupo esperado, String mensagem) {
        if (grupo.getStatus() != esperado) {
            throw new RegraNegocioException(mensagem);
        }
    }

    private Instant agora() {
        return clock.instant();
    }
}
