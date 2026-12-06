package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.client.FaculdadeGateway;
import br.com.uniamerica.sgd.client.UsuarioFaculdade;
import br.com.uniamerica.sgd.dto.AlunoResponse;
import br.com.uniamerica.sgd.dto.GrupoRequest;
import br.com.uniamerica.sgd.dto.GrupoResponse;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.MembroGrupo;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GrupoServiceTest {

    private static final Instant AGORA = Instant.parse("2026-11-23T12:00:00Z");

    @Mock
    private GrupoRepository grupoRepository;
    @Mock
    private DemandaRepository demandaRepository;
    @Mock
    private FaculdadeGateway faculdadeGateway;
    @Mock
    private AlunoService alunoService;

    private GrupoService grupoService;

    @BeforeEach
    void setUp() {
        grupoService = new GrupoService(grupoRepository, demandaRepository, faculdadeGateway, alunoService,
                Clock.fixed(AGORA, ZoneOffset.UTC));
        // por padrão o líder é do mesmo curso da demanda
        lenient().when(alunoService.cursoDoAluno(any())).thenReturn(Optional.of(Curso.ENGENHARIA_SOFTWARE));
    }

    // ---------- dados de apoio ----------

    private Demanda demanda(SituacaoDemanda situacao) {
        Empresa empresa = new Empresa();
        empresa.setId(1L);
        empresa.setNome("Acme");
        Demanda d = new Demanda();
        d.setId(10L);
        d.setTitulo("Sistema de estoque");
        d.setDescricao("Descrição");
        d.setEmpresa(empresa);
        d.setSituacao(situacao);
        d.getCursos().add(Curso.ENGENHARIA_SOFTWARE);
        return d;
    }

    private Grupo grupo(StatusGrupo status, SituacaoDemanda situacaoDemanda) {
        Grupo g = new Grupo();
        g.setId(5L);
        g.setNome("Grupo Alfa");
        g.setDemanda(demanda(situacaoDemanda));
        g.setLiderLogin("aluno");
        g.setLiderNome("Lucas Pereira");
        g.getMembros().add(new MembroGrupo("ana", "Ana Souza"));
        g.setStatus(status);
        g.setCriadoEm(AGORA.minus(Duration.ofHours(1)));
        return g;
    }

    private void alunosDaFaculdade() {
        when(faculdadeGateway.listarAlunos()).thenReturn(List.of(
                new UsuarioFaculdade("aluno", "Lucas Pereira", Perfil.ALUNO),
                new UsuarioFaculdade("ana", "Ana Souza", Perfil.ALUNO),
                new UsuarioFaculdade("bruno", "Bruno Lima", Perfil.ALUNO)));
    }

    private GrupoRequest pedido(String... membros) {
        return new GrupoRequest(10L, "  Grupo Alfa  ", List.of(membros));
    }

    // ---------- listarAlunos ----------

    @Test
    void listarAlunos_tiraQuemPediuEMarcaQuemJaEstaEmGrupo() {
        alunosDaFaculdade();
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of("bruno"));

        List<AlunoResponse> alunos = grupoService.listarAlunos("ALUNO");

        assertEquals(List.of(
                new AlunoResponse("ana", "Ana Souza", false),
                new AlunoResponse("bruno", "Bruno Lima", true)), alunos);
    }

    // ---------- criar ----------

    @Test
    void criar_lider_viraLiderEDemandaFicaEmAnalise() {
        Demanda demanda = demanda(SituacaoDemanda.DISPONIVEL);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of());
        alunosDaFaculdade();
        when(grupoRepository.save(any(Grupo.class))).thenAnswer(inv -> {
            Grupo g = inv.getArgument(0);
            g.setId(5L);
            return g;
        });

        GrupoResponse resposta = grupoService.criar(pedido("ana", "bruno"), "aluno");

        assertEquals(5L, resposta.id());
        assertEquals("Grupo Alfa", resposta.nome());
        assertEquals("Lucas Pereira", resposta.liderNome());
        assertEquals(List.of("Ana Souza", "Bruno Lima"), resposta.membros().stream().map(AlunoResponse::nome).toList());
        assertEquals(StatusGrupo.AGUARDANDO_ADMIN, resposta.status());
        assertEquals(AGORA, resposta.criadoEm());
        assertEquals(SituacaoDemanda.EM_ANALISE, demanda.getSituacao());
        verify(demandaRepository).flush();
    }

    @Test
    void criar_liderForaDaListaDeAlunos_usaOLoginComoNome() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of());
        alunosDaFaculdade();
        when(grupoRepository.save(any(Grupo.class))).thenAnswer(inv -> inv.getArgument(0));

        GrupoResponse resposta = grupoService.criar(pedido("ana"), "desconhecido");

        assertEquals("desconhecido", resposta.liderNome());
    }

    @Test
    void criar_demandaInexistente_lancaNaoEncontrado() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> grupoService.criar(pedido("ana"), "aluno"));
        verify(grupoRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = SituacaoDemanda.class, names = "DISPONIVEL", mode = EnumSource.Mode.EXCLUDE)
    void criar_demandaNaoDisponivel_lancaConflito(SituacaoDemanda situacao) {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(situacao)));

        ConflitoException ex = assertThrows(ConflitoException.class,
                () -> grupoService.criar(pedido("ana"), "aluno"));
        assertEquals(GrupoService.MENSAGEM_DEMANDA_INDISPONIVEL, ex.getMessage());
    }

    @Test
    void criar_demandaDeOutroCurso_lancaRegraNegocio() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(alunoService.cursoDoAluno("aluno")).thenReturn(Optional.of(Curso.DIREITO));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> grupoService.criar(pedido("ana"), "aluno"));
        assertEquals(GrupoService.MENSAGEM_DEMANDA_DE_OUTRO_CURSO, ex.getMessage());
        verify(grupoRepository, never()).save(any());
    }

    @Test
    void criar_liderSemCursoCadastrado_lancaRegraNegocio() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(alunoService.cursoDoAluno("aluno")).thenReturn(Optional.empty());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> grupoService.criar(pedido("ana"), "aluno"));
        assertEquals(GrupoService.MENSAGEM_DEMANDA_DE_OUTRO_CURSO, ex.getMessage());
    }

    @Test
    void criar_liderJaEmGrupo_lancaConflito() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of("aluno"));

        ConflitoException ex = assertThrows(ConflitoException.class,
                () -> grupoService.criar(pedido("ana"), "aluno"));
        assertEquals(GrupoService.MENSAGEM_LIDER_EM_GRUPO, ex.getMessage());
    }

    @Test
    void criar_colegaJaEmGrupo_lancaConflitoComONome() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of("bruno"));
        alunosDaFaculdade();

        ConflitoException ex = assertThrows(ConflitoException.class,
                () -> grupoService.criar(pedido("ana", "bruno"), "aluno"));
        assertEquals("Bruno Lima já está em outro grupo", ex.getMessage());
    }

    @Test
    void criar_colegaRepetido_lancaRegraNegocio() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of());
        alunosDaFaculdade();

        assertThrows(RegraNegocioException.class, () -> grupoService.criar(pedido("ana", "ana"), "aluno"));
    }

    @Test
    void criar_liderNaListaDeColegas_lancaRegraNegocio() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of());
        alunosDaFaculdade();

        assertThrows(RegraNegocioException.class, () -> grupoService.criar(pedido("aluno", "ana"), "aluno"));
    }

    @Test
    void criar_colegaInexistente_lancaRegraNegocio() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demanda(SituacaoDemanda.DISPONIVEL)));
        when(grupoRepository.findLoginsEmGrupos(StatusGrupo.ATIVOS)).thenReturn(List.of());
        alunosDaFaculdade();

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> grupoService.criar(pedido("fantasma"), "aluno"));
        assertEquals("Aluno não encontrado: fantasma", ex.getMessage());
    }

    // ---------- consultas ----------

    @Test
    void buscarDoAluno_devolveOGrupoMaisRecente() {
        Grupo recente = grupo(StatusGrupo.AGUARDANDO_ADMIN, SituacaoDemanda.EM_ANALISE);
        Grupo antigo = grupo(StatusGrupo.EXPIRADO, SituacaoDemanda.DISPONIVEL);
        antigo.setId(1L);
        when(grupoRepository.findDoAluno("ana")).thenReturn(List.of(recente, antigo));

        Optional<GrupoResponse> resposta = grupoService.buscarDoAluno("ana");

        assertTrue(resposta.isPresent());
        assertEquals(5L, resposta.get().id());
    }

    @Test
    void buscarDoAluno_semGrupo_devolveVazio() {
        when(grupoRepository.findDoAluno("ana")).thenReturn(List.of());

        assertTrue(grupoService.buscarDoAluno("ana").isEmpty());
    }

    @Test
    void listar_comStatus_filtraPorEles() {
        when(grupoRepository.findByStatusInOrderByCriadoEmAsc(List.of(StatusGrupo.AGUARDANDO_ADMIN)))
                .thenReturn(List.of(grupo(StatusGrupo.AGUARDANDO_ADMIN, SituacaoDemanda.EM_ANALISE)));

        List<GrupoResponse> lista = grupoService.listar(List.of(StatusGrupo.AGUARDANDO_ADMIN));

        assertEquals(1, lista.size());
        assertEquals("Sistema de estoque", lista.get(0).demandaTitulo());
        assertEquals("Acme", lista.get(0).empresaNome());
    }

    @Test
    void listar_semStatus_trazTodos() {
        when(grupoRepository.findByStatusInOrderByCriadoEmAsc(List.of(StatusGrupo.values()))).thenReturn(List.of());

        assertTrue(grupoService.listar(null).isEmpty());
        assertTrue(grupoService.listar(List.of()).isEmpty());
        verify(grupoRepository, times(2)).findByStatusInOrderByCriadoEmAsc(List.of(StatusGrupo.values()));
    }

    // ---------- aprovar ----------

    @Test
    void aprovar_definePrazoEReservaADemanda() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_ADMIN, SituacaoDemanda.EM_ANALISE);
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        GrupoResponse resposta = grupoService.aprovar(5L, 1440);

        assertEquals(StatusGrupo.AGUARDANDO_DEMANDANTE, resposta.status());
        assertEquals(AGORA.plus(Duration.ofHours(24)), resposta.prazoConfirmacao());
        assertEquals(SituacaoDemanda.RESERVADA, g.getDemanda().getSituacao());
        assertEquals(AGORA, g.getAtualizadoEm());
    }

    @Test
    void aprovar_pedidoJaAvaliado_lancaRegraNegocio() {
        when(grupoRepository.findById(5L))
                .thenReturn(Optional.of(grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA)));

        assertThrows(RegraNegocioException.class, () -> grupoService.aprovar(5L, 60));
    }

    @Test
    void aprovar_grupoInexistente_lancaNaoEncontrado() {
        when(grupoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> grupoService.aprovar(5L, 60));
    }

    // ---------- confirmar ----------

    @Test
    void confirmar_dentroDoPrazo_atribuiADemanda() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        g.setPrazoConfirmacao(AGORA.plusSeconds(60));
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        GrupoResponse resposta = grupoService.confirmar(5L);

        assertEquals(StatusGrupo.CONFIRMADO, resposta.status());
        assertEquals(SituacaoDemanda.ATRIBUIDA, g.getDemanda().getSituacao());
    }

    @Test
    void confirmar_prazoVencido_lancaRegraNegocio() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        g.setPrazoConfirmacao(AGORA);
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        assertThrows(RegraNegocioException.class, () -> grupoService.confirmar(5L));
        assertEquals(SituacaoDemanda.RESERVADA, g.getDemanda().getSituacao());
    }

    @Test
    void confirmar_semAprovacao_lancaRegraNegocio() {
        when(grupoRepository.findById(5L))
                .thenReturn(Optional.of(grupo(StatusGrupo.AGUARDANDO_ADMIN, SituacaoDemanda.EM_ANALISE)));

        assertThrows(RegraNegocioException.class, () -> grupoService.confirmar(5L));
    }

    // ---------- resposta da própria EMPRESA ----------

    @Test
    void listarDaEmpresa_soOsPedidosQueAEmpresaPodeVer() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        when(grupoRepository.findByDemandaEmpresaIdAndStatusInOrderByCriadoEmDesc(1L, List.of(
                StatusGrupo.AGUARDANDO_DEMANDANTE, StatusGrupo.CONFIRMADO,
                StatusGrupo.RECUSADO_DEMANDANTE, StatusGrupo.EXPIRADO))).thenReturn(List.of(g));

        List<GrupoResponse> lista = grupoService.listarDaEmpresa(1L);

        assertEquals(List.of(5L), lista.stream().map(GrupoResponse::id).toList());
    }

    @Test
    void confirmar_pelaEmpresaDona_atribuiADemanda() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        g.setPrazoConfirmacao(AGORA.plusSeconds(60));
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        assertEquals(StatusGrupo.CONFIRMADO, grupoService.confirmar(5L, 1L).status());
    }

    @Test
    void confirmar_pedidoDeOutraEmpresa_respondeComoInexistente() {
        when(grupoRepository.findById(5L))
                .thenReturn(Optional.of(grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA)));

        assertThrows(RecursoNaoEncontradoException.class, () -> grupoService.confirmar(5L, 2L));
    }

    @Test
    void recusar_pelaEmpresaDepoisDaAprovacao_devolveADemanda() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        assertEquals(StatusGrupo.RECUSADO_DEMANDANTE, grupoService.recusar(5L, 1L).status());
        assertEquals(SituacaoDemanda.DISPONIVEL, g.getDemanda().getSituacao());
    }

    @Test
    void recusar_pelaEmpresaAntesDaCoordenacao_lancaRegraNegocio() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_ADMIN, SituacaoDemanda.EM_ANALISE);
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        assertThrows(RegraNegocioException.class, () -> grupoService.recusar(5L, 1L));
        assertEquals(StatusGrupo.AGUARDANDO_ADMIN, g.getStatus());
    }

    // ---------- recusar ----------

    @Test
    void recusar_antesDaAprovacao_eRecusaDaCoordenacao() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_ADMIN, SituacaoDemanda.EM_ANALISE);
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        GrupoResponse resposta = grupoService.recusar(5L);

        assertEquals(StatusGrupo.RECUSADO_ADMIN, resposta.status());
        assertEquals(SituacaoDemanda.DISPONIVEL, g.getDemanda().getSituacao());
    }

    @Test
    void recusar_depoisDaAprovacao_eRecusaDoDemandante() {
        Grupo g = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(g));

        GrupoResponse resposta = grupoService.recusar(5L);

        assertEquals(StatusGrupo.RECUSADO_DEMANDANTE, resposta.status());
        assertEquals(SituacaoDemanda.DISPONIVEL, g.getDemanda().getSituacao());
    }

    @ParameterizedTest
    @EnumSource(value = StatusGrupo.class, names = {"CONFIRMADO", "RECUSADO_ADMIN", "RECUSADO_DEMANDANTE", "EXPIRADO"})
    void recusar_pedidoEncerrado_lancaRegraNegocio(StatusGrupo status) {
        when(grupoRepository.findById(5L)).thenReturn(Optional.of(grupo(status, SituacaoDemanda.ATRIBUIDA)));

        assertThrows(RegraNegocioException.class, () -> grupoService.recusar(5L));
    }

    // ---------- expiração ----------

    @Test
    void expirarPrazosVencidos_devolveAsDemandas() {
        Grupo vencido = grupo(StatusGrupo.AGUARDANDO_DEMANDANTE, SituacaoDemanda.RESERVADA);
        when(grupoRepository.findByStatusAndPrazoConfirmacaoBefore(StatusGrupo.AGUARDANDO_DEMANDANTE, AGORA))
                .thenReturn(List.of(vencido));

        grupoService.expirarPrazosVencidos();

        assertEquals(StatusGrupo.EXPIRADO, vencido.getStatus());
        assertEquals(SituacaoDemanda.DISPONIVEL, vencido.getDemanda().getSituacao());
    }

    @Test
    void expirarPrazosVencidos_semVencidos_naoMudaNada() {
        when(grupoRepository.findByStatusAndPrazoConfirmacaoBefore(StatusGrupo.AGUARDANDO_DEMANDANTE, AGORA))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> grupoService.expirarPrazosVencidos());
    }
}
