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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlunoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-06T12:00:00Z");

    @Mock
    private AlunoRepository alunoRepository;
    @Mock
    private FaculdadeGateway faculdadeGateway;

    private AlunoService alunoService;

    @BeforeEach
    void setUp() {
        alunoService = new AlunoService(alunoRepository, faculdadeGateway, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    private void alunosDaFaculdade() {
        when(faculdadeGateway.listarAlunos()).thenReturn(List.of(
                new UsuarioFaculdade("ana", "Ana Souza", Perfil.ALUNO),
                new UsuarioFaculdade("bruno", "Bruno Lima", Perfil.ALUNO)));
    }

    private Aluno aluno(Long id, String login, Curso curso, Long versao) {
        Aluno a = new Aluno();
        a.setId(id);
        a.setLogin(login);
        a.setNome("Ana Souza");
        a.setCurso(curso);
        a.setCriadoEm(AGORA);
        a.setVersao(versao);
        return a;
    }

    // ---------- criar ----------

    @Test
    void criar_pegaONomeDaFaculdadeEGrava() {
        alunosDaFaculdade();
        when(alunoRepository.existsByLoginIgnoreCase("ANA")).thenReturn(false);
        when(alunoRepository.save(any(Aluno.class))).thenAnswer(inv -> {
            Aluno a = inv.getArgument(0);
            a.setId(1L);
            return a;
        });

        AlunoCadastroResponse resposta = alunoService.criar(
                new AlunoCadastroRequest("  ANA ", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS, null));

        assertEquals(1L, resposta.id());
        assertEquals("ana", resposta.login());
        assertEquals("Ana Souza", resposta.nome());
        assertEquals(Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS, resposta.curso());
        assertEquals(AGORA, resposta.criadoEm());
    }

    @Test
    void criar_loginJaCadastrado_lancaConflito() {
        when(alunoRepository.existsByLoginIgnoreCase("ana")).thenReturn(true);

        ConflitoException ex = assertThrows(ConflitoException.class,
                () -> alunoService.criar(new AlunoCadastroRequest("ana", Curso.DIREITO, null)));
        assertEquals(AlunoService.MENSAGEM_LOGIN_REPETIDO, ex.getMessage());
        verify(alunoRepository, never()).save(any());
    }

    @Test
    void criar_alunoForaDaFaculdade_lancaRegraNegocio() {
        alunosDaFaculdade();

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> alunoService.criar(new AlunoCadastroRequest("fantasma", Curso.DIREITO, null)));
        assertEquals(AlunoService.MENSAGEM_ALUNO_FORA_DA_FACULDADE + "fantasma", ex.getMessage());
        verify(alunoRepository, never()).save(any());
    }

    // ---------- atualizar ----------

    @Test
    void atualizar_trocaOCurso() {
        Aluno existente = aluno(1L, "ana", Curso.DIREITO, 0L);
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(alunoRepository.save(existente)).thenReturn(existente);

        AlunoCadastroResponse resposta = alunoService.atualizar(1L,
                new AlunoCadastroRequest("ana", Curso.ENGENHARIA_SOFTWARE, 0L));

        assertEquals(Curso.ENGENHARIA_SOFTWARE, resposta.curso());
        verify(alunoRepository).flush();
    }

    @Test
    void atualizar_semVersao_lancaRegraNegocio() {
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno(1L, "ana", Curso.DIREITO, 0L)));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> alunoService.atualizar(1L, new AlunoCadastroRequest("ana", Curso.DIREITO, null)));
        assertEquals(AlunoService.MENSAGEM_VERSAO_OBRIGATORIA, ex.getMessage());
    }

    @Test
    void atualizar_versaoDesatualizada_lancaConflitoDeVersao() {
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno(1L, "ana", Curso.DIREITO, 3L)));

        assertThrows(ObjectOptimisticLockingFailureException.class,
                () -> alunoService.atualizar(1L, new AlunoCadastroRequest("ana", Curso.DIREITO, 2L)));
        verify(alunoRepository, never()).save(any());
    }

    @Test
    void atualizar_trocandoOLogin_lancaRegraNegocio() {
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(aluno(1L, "ana", Curso.DIREITO, 0L)));

        assertThrows(RegraNegocioException.class,
                () -> alunoService.atualizar(1L, new AlunoCadastroRequest("bruno", Curso.DIREITO, 0L)));
    }

    @Test
    void atualizar_inexistente_lancaNaoEncontrado() {
        when(alunoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> alunoService.atualizar(9L, new AlunoCadastroRequest("ana", Curso.DIREITO, 0L)));
    }

    // ---------- excluir / consultas ----------

    @Test
    void excluir_apagaOCadastro() {
        Aluno existente = aluno(1L, "ana", Curso.DIREITO, 0L);
        when(alunoRepository.findById(1L)).thenReturn(Optional.of(existente));

        alunoService.excluir(1L);

        verify(alunoRepository).delete(existente);
    }

    @Test
    void excluir_inexistente_lancaNaoEncontrado() {
        when(alunoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> alunoService.excluir(9L));
        verify(alunoRepository, never()).delete(any(Aluno.class));
    }

    @Test
    void listarDaFaculdade_marcaQuemJaTemCurso() {
        alunosDaFaculdade();
        when(alunoRepository.findAll()).thenReturn(List.of(aluno(1L, "ANA", Curso.DIREITO, 0L)));

        List<AlunoFaculdadeResponse> lista = alunoService.listarDaFaculdade();

        assertEquals(List.of(
                new AlunoFaculdadeResponse("ana", "Ana Souza", true),
                new AlunoFaculdadeResponse("bruno", "Bruno Lima", false)), lista);
    }

    @Test
    void cursoDoAluno_semCadastro_vazio() {
        when(alunoRepository.findByLoginIgnoreCase("ana")).thenReturn(Optional.empty());

        assertTrue(alunoService.cursoDoAluno("ana").isEmpty());
    }

    @Test
    void ehAluno_conferePeloPerfil() {
        var aluno = new UsernamePasswordAuthenticationToken("ana", null,
                List.of(new SimpleGrantedAuthority("ROLE_ALUNO")));
        var admin = new UsernamePasswordAuthenticationToken("admin", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertTrue(alunoService.ehAluno(aluno));
        assertFalse(alunoService.ehAluno(admin));
    }
}
