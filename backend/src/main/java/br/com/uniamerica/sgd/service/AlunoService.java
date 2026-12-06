package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.client.FaculdadeGateway;
import br.com.uniamerica.sgd.client.UsuarioFaculdade;
import br.com.uniamerica.sgd.dto.AlunoCadastroRequest;
import br.com.uniamerica.sgd.dto.AlunoCadastroResponse;
import br.com.uniamerica.sgd.dto.AlunoFaculdadeResponse;
import br.com.uniamerica.sgd.entity.Aluno;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.AlunoRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** CRUD de alunos (coordenação): liga cada aluno da faculdade ao seu curso. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlunoService {

    static final String MENSAGEM_LOGIN_REPETIDO = "Este aluno já está cadastrado";
    static final String MENSAGEM_ALUNO_FORA_DA_FACULDADE = "Aluno não encontrado na faculdade: ";
    static final String MENSAGEM_VERSAO_OBRIGATORIA = "A versão do cadastro é obrigatória na edição";

    private static final String ROLE_ALUNO = "ROLE_" + Perfil.ALUNO.name();

    private final AlunoRepository alunoRepository;
    private final FaculdadeGateway faculdadeGateway;
    private final Clock clock;

    /** Filtros opcionais: nome ou login (parte) e curso. */
    @Transactional(readOnly = true)
    public List<AlunoCadastroResponse> listar(String busca, Curso curso) {
        return alunoRepository.findAll(filtrar(busca, curso), Sort.by("nome", "login")).stream()
                .map(AlunoCadastroResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlunoCadastroResponse buscarPorId(Long id) {
        return AlunoCadastroResponse.from(buscar(id));
    }

    /** Alunos da API da faculdade, marcando quem já tem curso (para o formulário). */
    @Transactional(readOnly = true)
    public List<AlunoFaculdadeResponse> listarDaFaculdade() {
        Set<String> cadastrados = alunoRepository.findAll().stream()
                .map(a -> a.getLogin().toLowerCase())
                .collect(Collectors.toSet());
        return faculdadeGateway.listarAlunos().stream()
                .map(u -> new AlunoFaculdadeResponse(u.login(), u.nome(), cadastrados.contains(u.login().toLowerCase())))
                .toList();
    }

    @Transactional
    public AlunoCadastroResponse criar(AlunoCadastroRequest request) {
        String login = request.login().trim();
        log.info("Cadastrando o aluno '{}' no curso {}", login, request.curso());

        if (alunoRepository.existsByLoginIgnoreCase(login)) {
            throw new ConflitoException(MENSAGEM_LOGIN_REPETIDO);
        }
        UsuarioFaculdade daFaculdade = buscarNaFaculdade(login);

        Aluno aluno = new Aluno();
        aluno.setLogin(daFaculdade.login());
        aluno.setNome(daFaculdade.nome());
        aluno.setCurso(request.curso());
        aluno.setCriadoEm(clock.instant());

        Aluno salvo = alunoRepository.save(aluno);
        log.info("Aluno {} cadastrado", salvo.getId());
        return AlunoCadastroResponse.from(salvo);
    }

    /** Troca o curso (o login não muda: para outro aluno, exclua e cadastre de novo). */
    @Transactional
    public AlunoCadastroResponse atualizar(Long id, AlunoCadastroRequest request) {
        log.info("Atualizando o aluno {}", id);
        Aluno aluno = buscar(id);

        if (request.versao() == null) {
            throw new RegraNegocioException(MENSAGEM_VERSAO_OBRIGATORIA);
        }
        if (!Objects.equals(request.versao(), aluno.getVersao())) {
            throw new ObjectOptimisticLockingFailureException(Aluno.class, id);
        }
        if (!aluno.getLogin().equalsIgnoreCase(request.login().trim())) {
            throw new RegraNegocioException("O login do aluno não pode ser alterado");
        }

        aluno.setCurso(request.curso());
        Aluno salvo = alunoRepository.save(aluno);
        // flush para devolver a versão nova (409 se outra edição gravou antes)
        alunoRepository.flush();
        log.info("Aluno {} agora está no curso {}", id, salvo.getCurso());
        return AlunoCadastroResponse.from(salvo);
    }

    @Transactional
    public void excluir(Long id) {
        Aluno aluno = buscar(id);
        alunoRepository.delete(aluno);
        log.info("Aluno {} ('{}') excluído", id, aluno.getLogin());
    }

    /** Curso do aluno; vazio se ainda não foi cadastrado. */
    @Transactional(readOnly = true)
    public Optional<Curso> cursoDoAluno(String login) {
        return alunoRepository.findByLoginIgnoreCase(login).map(Aluno::getCurso);
    }

    public boolean ehAluno(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> ROLE_ALUNO.equals(a.getAuthority()));
    }

    private Aluno buscar(Long id) {
        return alunoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado: " + id));
    }

    private UsuarioFaculdade buscarNaFaculdade(String login) {
        return faculdadeGateway.listarAlunos().stream()
                .filter(u -> u.login().equalsIgnoreCase(login))
                .findFirst()
                .orElseThrow(() -> new RegraNegocioException(MENSAGEM_ALUNO_FORA_DA_FACULDADE + login));
    }

    private static Specification<Aluno> filtrar(String busca, Curso curso) {
        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            if (busca != null && !busca.isBlank()) {
                String termo = "%" + busca.trim().toLowerCase() + "%";
                predicados.add(cb.or(
                        cb.like(cb.lower(root.get("nome")), termo),
                        cb.like(cb.lower(root.get("login")), termo)));
            }
            if (curso != null) {
                predicados.add(cb.equal(root.get("curso"), curso));
            }
            return cb.and(predicados.toArray(new Predicate[0]));
        };
    }
}
