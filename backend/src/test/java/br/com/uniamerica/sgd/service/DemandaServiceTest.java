package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.DemandaRequest;
import br.com.uniamerica.sgd.dto.DemandaResponse;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.ImpactoDemanda;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.entity.TipoInstituicao;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemandaServiceTest {

    @Mock
    private DemandaRepository demandaRepository;
    @Mock
    private EmpresaRepository empresaRepository;
    @InjectMocks
    private DemandaService demandaService;

    private Empresa empresa() {
        Empresa e = new Empresa();
        e.setId(1L);
        e.setNome("Acme");
        return e;
    }

    /** Pedido com o formulário completo; os testes só variam os campos antigos. */
    static DemandaRequest novoRequest(String titulo, String descricao, String tecnologias, Long empresaId,
                                      SituacaoDemanda situacao, Long versao) {
        return new DemandaRequest(titulo, descricao, tecnologias, empresaId, situacao, versao,
                TipoInstituicao.EMPRESA_PRIVADA, " Foz do Iguaçu ", "Maria Souza", " Maria@Acme.com ",
                "(45) 99999-8888", Set.of(Curso.ENGENHARIA_SOFTWARE, Curso.ADMINISTRACAO), 2,
                "Resultados esperados", ImpactoDemanda.ALTO, "3 meses");
    }

    private DemandaRequest request(Long empresaId, Long versao) {
        return novoRequest("Sistema de estoque", "Descrição", "Java, Angular",
                empresaId, null, versao);
    }

    private Demanda demandaExistente(SituacaoDemanda situacao) {
        Demanda d = new Demanda();
        d.setId(10L);
        d.setTitulo("Antigo título");
        d.setDescricao("Antiga");
        d.setEmpresa(empresa());
        d.setSituacao(situacao);
        d.setVersao(0L);
        return d;
    }

    @Test
    void deveCriarDemandaComDadosValidos() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.existsByTituloIgnoreCaseAndEmpresaId("Sistema de estoque", 1L)).thenReturn(false);
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> {
            Demanda d = inv.getArgument(0);
            d.setId(10L);
            return d;
        });

        DemandaResponse resposta = demandaService.criar(request(1L, null));

        assertEquals(10L, resposta.id());
        assertEquals("Sistema de estoque", resposta.titulo());
        assertEquals(SituacaoDemanda.DISPONIVEL, resposta.situacao());
        verify(demandaRepository).save(any(Demanda.class));
    }

    @Test
    void deveRespeitarSituacaoInformadaAoCriar() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.existsByTituloIgnoreCaseAndEmpresaId(any(), any())).thenReturn(false);
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));
        DemandaRequest req = novoRequest("Sistema de estoque", "Desc", null, 1L,
                SituacaoDemanda.ENCERRADA, null);

        DemandaResponse resposta = demandaService.criar(req);

        assertEquals(SituacaoDemanda.ENCERRADA, resposta.situacao());
    }

    @Test
    void deveLancarExcecaoQuandoEmpresaNaoExiste() {
        when(empresaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> demandaService.criar(request(99L, null)));
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoTituloRepetidoNaMesmaEmpresa() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.existsByTituloIgnoreCaseAndEmpresaId("Sistema de estoque", 1L)).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> demandaService.criar(request(1L, null)));
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void deveAtualizarDemandaComSucesso() {
        Demanda existente = demandaExistente(SituacaoDemanda.DISPONIVEL);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));
        DemandaRequest req = novoRequest("Novo título", "Nova desc", "Spring", 1L,
                SituacaoDemanda.ENCERRADA, 0L);

        DemandaResponse resposta = demandaService.atualizar(10L, req);

        assertEquals("Novo título", resposta.titulo());
        assertEquals(SituacaoDemanda.ENCERRADA, resposta.situacao());
        verify(demandaRepository).save(existente);
    }

    @Test
    void deveManterSituacaoQuandoNaoInformadaNaAtualizacao() {
        Demanda existente = demandaExistente(SituacaoDemanda.DISPONIVEL);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));

        DemandaResponse resposta = demandaService.atualizar(10L, request(1L, 0L));

        assertEquals(SituacaoDemanda.DISPONIVEL, resposta.situacao());
    }

    @Test
    void deveLancarExcecaoQuandoAtualizarDemandaInexistente() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> demandaService.atualizar(10L, request(1L, 0L)));
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoAtualizarDemandaEncerrada() {
        when(demandaRepository.findById(10L))
                .thenReturn(Optional.of(demandaExistente(SituacaoDemanda.ENCERRADA)));

        assertThrows(RegraNegocioException.class,
                () -> demandaService.atualizar(10L, request(1L, 0L)));
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoVersaoDesatualizada() {
        when(demandaRepository.findById(10L))
                .thenReturn(Optional.of(demandaExistente(SituacaoDemanda.DISPONIVEL)));

        assertThrows(ObjectOptimisticLockingFailureException.class,
                () -> demandaService.atualizar(10L, request(1L, 5L)));
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoAtualizarComEmpresaInexistente() {
        when(demandaRepository.findById(10L))
                .thenReturn(Optional.of(demandaExistente(SituacaoDemanda.DISPONIVEL)));
        when(empresaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> demandaService.atualizar(10L, request(99L, 0L)));
    }

    // ---------- situações do fluxo de grupos ----------

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = SituacaoDemanda.class,
            names = {"EM_ANALISE", "RESERVADA", "ATRIBUIDA"})
    void naoDeveCriarDemandaComSituacaoDeGrupo(SituacaoDemanda situacao) {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = novoRequest("Sistema de estoque", "Desc", null, 1L, situacao, null);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class, () -> demandaService.criar(req));
        assertEquals(DemandaService.MENSAGEM_SITUACAO_DE_GRUPO, ex.getMessage());
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void naoDeveMudarSituacaoDeDemandaQueEstaComUmGrupo() {
        Demanda existente = demandaExistente(SituacaoDemanda.RESERVADA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = novoRequest("Novo título", "Nova desc", null, 1L,
                SituacaoDemanda.DISPONIVEL, 0L);

        assertThrows(RegraNegocioException.class, () -> demandaService.atualizar(10L, req));
        assertEquals(SituacaoDemanda.RESERVADA, existente.getSituacao());
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void naoDevePassarDemandaParaSituacaoDeGrupoPeloFormulario() {
        Demanda existente = demandaExistente(SituacaoDemanda.DISPONIVEL);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = novoRequest("Novo título", "Nova desc", null, 1L,
                SituacaoDemanda.ATRIBUIDA, 0L);

        assertThrows(RegraNegocioException.class, () -> demandaService.atualizar(10L, req));
    }

    @Test
    void deveEncerrarDemandaEmAndamento() {
        Demanda existente = demandaExistente(SituacaoDemanda.ATRIBUIDA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));
        DemandaRequest req = novoRequest("Antigo título", "Antiga", null, 1L,
                SituacaoDemanda.ENCERRADA, 0L);

        DemandaResponse resposta = demandaService.atualizar(10L, req);

        assertEquals(SituacaoDemanda.ENCERRADA, resposta.situacao());
    }

    @Test
    void naoDeveDevolverDemandaEmAndamentoParaDisponivel() {
        Demanda existente = demandaExistente(SituacaoDemanda.ATRIBUIDA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = novoRequest("Antigo título", "Antiga", null, 1L,
                SituacaoDemanda.DISPONIVEL, 0L);

        assertThrows(RegraNegocioException.class, () -> demandaService.atualizar(10L, req));
        assertEquals(SituacaoDemanda.ATRIBUIDA, existente.getSituacao());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = SituacaoDemanda.class, names = {"EM_ANALISE", "RESERVADA"})
    void naoDeveEncerrarDemandaQueAindaNaoFoiAceita(SituacaoDemanda situacao) {
        Demanda existente = demandaExistente(situacao);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = novoRequest("Antigo título", "Antiga", null, 1L,
                SituacaoDemanda.ENCERRADA, 0L);

        assertThrows(RegraNegocioException.class, () -> demandaService.atualizar(10L, req));
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void deveEditarDadosDeDemandaComGrupoMantendoASituacao() {
        Demanda existente = demandaExistente(SituacaoDemanda.EM_ANALISE);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));
        DemandaRequest req = novoRequest("Novo título", "Nova desc", null, 1L,
                SituacaoDemanda.EM_ANALISE, 0L);

        DemandaResponse resposta = demandaService.atualizar(10L, req);

        assertEquals("Novo título", resposta.titulo());
        assertEquals(SituacaoDemanda.EM_ANALISE, resposta.situacao());
    }

    // ---------- empresa aprovada / filtro da EMPRESA ----------

    @Test
    void naoDeveCriarDemandaParaEmpresaNaoAprovada() {
        Empresa pendente = empresa();
        pendente.setStatus(StatusEmpresa.PENDENTE);
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(pendente));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> demandaService.criar(request(1L, null)));
        assertEquals(DemandaService.MENSAGEM_EMPRESA_NAO_APROVADA, ex.getMessage());
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void naoDeveTrocarDemandaParaEmpresaNaoAprovada() {
        Demanda existente = demandaExistente(SituacaoDemanda.DISPONIVEL);
        Empresa desativada = new Empresa();
        desativada.setId(2L);
        desativada.setNome("Globex");
        desativada.setStatus(StatusEmpresa.DESATIVADA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(2L)).thenReturn(Optional.of(desativada));

        assertThrows(RegraNegocioException.class, () -> demandaService.atualizar(10L, request(2L, 0L)));
    }

    @Test
    void deveBuscarDemandaDaPropriaEmpresa() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demandaExistente(SituacaoDemanda.DISPONIVEL)));

        assertEquals(10L, demandaService.buscarPorId(10L, 1L).id());
    }

    @Test
    void demandaDeOutraEmpresa_respondeComoInexistente() {
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(demandaExistente(SituacaoDemanda.DISPONIVEL)));

        assertThrows(RecursoNaoEncontradoException.class, () -> demandaService.buscarPorId(10L, 2L));
    }

    // ---- cadastro pela própria EMPRESA ----

    @Test
    void empresaCriaDemandaParaElaMesmaIgnorandoEmpresaESituacaoDoCorpo() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.existsByTituloIgnoreCaseAndEmpresaId("Sistema de estoque", 1L)).thenReturn(false);
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));

        // tenta mandar outra empresa e a demanda já encerrada: vale a do token e DISPONIVEL
        DemandaResponse resposta = demandaService.criar(
                novoRequest("Sistema de estoque", "Problema", null, 2L, SituacaoDemanda.ENCERRADA, null), 1L);

        assertEquals(1L, resposta.empresaId());
        assertEquals("Acme", resposta.empresaNome());
        assertEquals(SituacaoDemanda.DISPONIVEL, resposta.situacao());
        assertTrue(resposta.criadaPelaEmpresa());
        verify(empresaRepository, never()).findById(2L);
    }

    @Test
    void empresaNaoAprovadaNaoCriaDemanda() {
        Empresa pendente = empresa();
        pendente.setStatus(StatusEmpresa.PENDENTE);
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(pendente));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> demandaService.criar(request(null, null), 1L));

        assertEquals(DemandaService.MENSAGEM_EMPRESA_NAO_APROVADA, ex.getMessage());
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void coordenacaoSemEmpresaRecebeErro() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> demandaService.criar(request(null, null)));

        assertEquals(DemandaService.MENSAGEM_EMPRESA_OBRIGATORIA, ex.getMessage());
        verifyNoInteractions(empresaRepository);
    }

    @Test
    void coordenacaoCriaComFormularioCompletoEMarcaQueNaoFoiAEmpresa() {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));

        DemandaResponse r = demandaService.criar(request(1L, null));

        assertFalse(r.criadaPelaEmpresa());
        assertEquals(TipoInstituicao.EMPRESA_PRIVADA, r.tipoInstituicao());
        assertEquals("Foz do Iguaçu", r.cidade());
        assertEquals("Maria Souza", r.responsavelNome());
        assertEquals("maria@acme.com", r.responsavelEmail());
        assertEquals("(45) 99999-8888", r.responsavelWhatsapp());
        // na ordem do enum, não na do Set
        assertEquals(java.util.List.of(Curso.ADMINISTRACAO, Curso.ENGENHARIA_SOFTWARE), r.cursos());
        assertEquals(2, r.quantidadeGrupos());
        assertEquals("Resultados esperados", r.resultadosEsperados());
        assertEquals(ImpactoDemanda.ALTO, r.impacto());
        assertEquals("3 meses", r.expectativaPrazo());
    }

    @Test
    void edicaoTrocaOsCursosEMantemQuemCriou() {
        Demanda existente = demandaExistente(SituacaoDemanda.DISPONIVEL);
        existente.setCriadaPelaEmpresa(true);
        existente.getCursos().add(Curso.DIREITO);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));

        DemandaResponse r = demandaService.atualizar(10L, new DemandaRequest("Antigo título", "Antiga", null, 1L,
                null, 0L, TipoInstituicao.OUTRA, "Cascavel", "João", "joao@x.com", "45999998888", null, 1,
                "Resultado", ImpactoDemanda.BAIXO, "1 semestre"));

        assertTrue(r.cursos().isEmpty());
        assertTrue(r.criadaPelaEmpresa());
        assertEquals(TipoInstituicao.OUTRA, r.tipoInstituicao());
    }
}
