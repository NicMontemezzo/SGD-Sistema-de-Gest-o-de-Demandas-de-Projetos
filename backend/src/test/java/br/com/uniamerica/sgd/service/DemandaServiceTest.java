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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.Optional;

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
        Empresa e = new Empresa();          // ajuste se a Empresa do Integrante 3 não tiver construtor/setters
        e.setId(1L);
        e.setNome("Acme");
        return e;
    }

    private DemandaRequest request(Long empresaId, Long versao) {
        return new DemandaRequest("Sistema de estoque", "Descrição", "Java, Angular",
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
        DemandaRequest req = new DemandaRequest("Sistema de estoque", "Desc", null, 1L,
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
        DemandaRequest req = new DemandaRequest("Novo título", "Nova desc", "Spring", 1L,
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

    // ---------- situações do fluxo de grupos (EM_ANALISE, RESERVADA, ATRIBUIDA) ----------

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = SituacaoDemanda.class,
            names = {"EM_ANALISE", "RESERVADA", "ATRIBUIDA"})
    void naoDeveCriarDemandaComSituacaoDeGrupo(SituacaoDemanda situacao) {
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = new DemandaRequest("Sistema de estoque", "Desc", null, 1L, situacao, null);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class, () -> demandaService.criar(req));
        assertEquals(DemandaService.MENSAGEM_SITUACAO_DE_GRUPO, ex.getMessage());
        verify(demandaRepository, never()).save(any());
    }

    @Test
    void naoDeveMudarSituacaoDeDemandaQueEstaComUmGrupo() {
        Demanda existente = demandaExistente(SituacaoDemanda.RESERVADA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = new DemandaRequest("Novo título", "Nova desc", null, 1L,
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
        DemandaRequest req = new DemandaRequest("Novo título", "Nova desc", null, 1L,
                SituacaoDemanda.ATRIBUIDA, 0L);

        assertThrows(RegraNegocioException.class, () -> demandaService.atualizar(10L, req));
    }

    @Test
    void deveEncerrarDemandaEmAndamento() {
        Demanda existente = demandaExistente(SituacaoDemanda.ATRIBUIDA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        when(demandaRepository.save(any(Demanda.class))).thenAnswer(inv -> inv.getArgument(0));
        DemandaRequest req = new DemandaRequest("Antigo título", "Antiga", null, 1L,
                SituacaoDemanda.ENCERRADA, 0L);

        DemandaResponse resposta = demandaService.atualizar(10L, req);

        assertEquals(SituacaoDemanda.ENCERRADA, resposta.situacao());
    }

    @Test
    void naoDeveDevolverDemandaEmAndamentoParaDisponivel() {
        Demanda existente = demandaExistente(SituacaoDemanda.ATRIBUIDA);
        when(demandaRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(empresa()));
        DemandaRequest req = new DemandaRequest("Antigo título", "Antiga", null, 1L,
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
        DemandaRequest req = new DemandaRequest("Antigo título", "Antiga", null, 1L,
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
        DemandaRequest req = new DemandaRequest("Novo título", "Nova desc", null, 1L,
                SituacaoDemanda.EM_ANALISE, 0L);

        DemandaResponse resposta = demandaService.atualizar(10L, req);

        assertEquals("Novo título", resposta.titulo());
        assertEquals(SituacaoDemanda.EM_ANALISE, resposta.situacao());
    }

    // ---------- empresa precisa estar aprovada / a EMPRESA só vê as próprias ----------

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
}
