package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.CadastroEmpresaRequest;
import br.com.uniamerica.sgd.dto.EmpresaDetalheResponse;
import br.com.uniamerica.sgd.dto.EmpresaResponse;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.EmpresaNaoAprovadaException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    private static final Instant AGORA = Instant.parse("2026-11-28T12:00:00Z");

    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private EmpresaService empresaService;

    @BeforeEach
    void setUp() {
        empresaService = new EmpresaService(empresaRepository, passwordEncoder, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    private Empresa empresa(Long id, String nome, StatusEmpresa status) {
        Empresa e = new Empresa();
        e.setId(id);
        e.setNome(nome);
        e.setCnpj("00.000.000/0001-0" + id);
        e.setEmail(nome.toLowerCase() + "@empresa.com");
        e.setStatus(status);
        return e;
    }

    private CadastroEmpresaRequest cadastro() {
        return new CadastroEmpresaRequest("  Tech Iguaçu  ", "11444777000161", "  Maria Souza ",
                "  Contato@TechIguacu.com ", "(45) 99999-8888", "senhaforte123");
    }

    private Authentication logado(String login, String role) {
        return new UsernamePasswordAuthenticationToken(login, null, List.of(new SimpleGrantedAuthority(role)));
    }

    // ---------- listar / buscar ----------

    @Test
    void listar_trazSoAsAprovadas() {
        when(empresaRepository.findAllByStatusOrderByNomeAsc(StatusEmpresa.APROVADA))
                .thenReturn(List.of(empresa(2L, "Acme", StatusEmpresa.APROVADA),
                        empresa(1L, "Beta", StatusEmpresa.APROVADA)));

        List<EmpresaResponse> empresas = empresaService.listar();

        assertEquals(List.of("Acme", "Beta"), empresas.stream().map(EmpresaResponse::nome).toList());
    }

    @Test
    void listar_semEmpresas_devolveListaVazia() {
        when(empresaRepository.findAllByStatusOrderByNomeAsc(StatusEmpresa.APROVADA)).thenReturn(List.of());

        assertTrue(empresaService.listar().isEmpty());
    }

    @Test
    void buscarPorId_existente() {
        Empresa acme = empresa(1L, "Acme", StatusEmpresa.APROVADA);
        when(empresaRepository.findById(1L)).thenReturn(Optional.of(acme));

        assertSame(acme, empresaService.buscarPorId(1L));
    }

    @Test
    void buscarPorId_inexistente_lancaNaoEncontrado() {
        when(empresaRepository.findById(99L)).thenReturn(Optional.empty());

        RecursoNaoEncontradoException ex = assertThrows(RecursoNaoEncontradoException.class,
                () -> empresaService.buscarPorId(99L));
        assertEquals("Empresa 99 não encontrada", ex.getMessage());
    }

    // ---------- cadastrar ----------

    @Test
    void cadastrar_ficaPendenteComSenhaCriptografadaECnpjFormatado() {
        when(empresaRepository.existsByCnpj("11.444.777/0001-61")).thenReturn(false);
        when(empresaRepository.existsByEmailIgnoreCase("contato@techiguacu.com")).thenReturn(false);
        when(passwordEncoder.encode("senhaforte123")).thenReturn("$2a$hash");
        when(empresaRepository.save(any(Empresa.class))).thenAnswer(inv -> {
            Empresa e = inv.getArgument(0);
            e.setId(7L);
            return e;
        });

        EmpresaDetalheResponse resposta = empresaService.cadastrar(cadastro());

        ArgumentCaptor<Empresa> salva = ArgumentCaptor.forClass(Empresa.class);
        verify(empresaRepository).save(salva.capture());
        assertEquals("$2a$hash", salva.getValue().getSenhaHash());
        assertEquals(7L, resposta.id());
        assertEquals("Tech Iguaçu", resposta.nome());
        assertEquals("11.444.777/0001-61", resposta.cnpj());
        assertEquals("Maria Souza", resposta.responsavel());
        assertEquals("contato@techiguacu.com", resposta.email());
        assertEquals(StatusEmpresa.PENDENTE, resposta.status());
        assertEquals(AGORA, resposta.cadastradaEm());
    }

    @Test
    void cadastrar_cnpjRepetido_lancaConflito() {
        when(empresaRepository.existsByCnpj("11.444.777/0001-61")).thenReturn(true);

        ConflitoException ex = assertThrows(ConflitoException.class, () -> empresaService.cadastrar(cadastro()));
        assertEquals(EmpresaService.MENSAGEM_CNPJ_REPETIDO, ex.getMessage());
        verify(empresaRepository, never()).save(any());
    }

    @Test
    void cadastrar_emailRepetido_lancaConflito() {
        when(empresaRepository.existsByCnpj(any())).thenReturn(false);
        when(empresaRepository.existsByEmailIgnoreCase("contato@techiguacu.com")).thenReturn(true);

        ConflitoException ex = assertThrows(ConflitoException.class, () -> empresaService.cadastrar(cadastro()));
        assertEquals(EmpresaService.MENSAGEM_EMAIL_REPETIDO, ex.getMessage());
        verify(empresaRepository, never()).save(any());
    }

    @Test
    void formatarCnpj_aceitaComOuSemPontuacao() {
        assertEquals("11.444.777/0001-61", EmpresaService.formatarCnpj("11444777000161"));
        assertEquals("11.444.777/0001-61", EmpresaService.formatarCnpj("11.444.777/0001-61"));
    }

    // ---------- listarCadastros ----------

    @Test
    void listarCadastros_comStatus_filtraPorEles() {
        when(empresaRepository.findByStatusIn(eq(List.of(StatusEmpresa.PENDENTE)), any(Sort.class)))
                .thenReturn(List.of(empresa(3L, "Nova", StatusEmpresa.PENDENTE)));

        List<EmpresaDetalheResponse> lista = empresaService.listarCadastros(List.of(StatusEmpresa.PENDENTE));

        assertEquals(1, lista.size());
        assertEquals(StatusEmpresa.PENDENTE, lista.get(0).status());
    }

    @Test
    void listarCadastros_semStatus_trazTodos() {
        when(empresaRepository.findByStatusIn(eq(List.of(StatusEmpresa.values())), any(Sort.class)))
                .thenReturn(List.of());

        assertTrue(empresaService.listarCadastros(null).isEmpty());
        assertTrue(empresaService.listarCadastros(List.of()).isEmpty());
    }

    // ---------- aprovar / reprovar / desativar ----------

    @ParameterizedTest
    @EnumSource(value = StatusEmpresa.class, names = {"PENDENTE", "REPROVADA", "DESATIVADA"})
    void aprovar_aprovaOuReativaERegistraQuemAvaliou(StatusEmpresa status) {
        Empresa e = empresa(3L, "Nova", status);
        e.setMotivoStatus("motivo antigo");
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(e));

        EmpresaDetalheResponse resposta = empresaService.aprovar(3L, "admin");

        assertEquals(StatusEmpresa.APROVADA, resposta.status());
        assertNull(resposta.motivoStatus());
        assertEquals("admin", resposta.avaliadaPor());
        assertEquals(AGORA, resposta.avaliadaEm());
    }

    @Test
    void aprovar_jaAprovada_lancaRegraNegocio() {
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(empresa(3L, "Nova", StatusEmpresa.APROVADA)));

        assertThrows(RegraNegocioException.class, () -> empresaService.aprovar(3L, "admin"));
    }

    @Test
    void reprovar_pendente_guardaOMotivo() {
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(empresa(3L, "Nova", StatusEmpresa.PENDENTE)));

        EmpresaDetalheResponse resposta = empresaService.reprovar(3L, "  CNPJ de outra empresa  ", "admin");

        assertEquals(StatusEmpresa.REPROVADA, resposta.status());
        assertEquals("CNPJ de outra empresa", resposta.motivoStatus());
    }

    @ParameterizedTest
    @EnumSource(value = StatusEmpresa.class, names = {"APROVADA", "REPROVADA", "DESATIVADA"})
    void reprovar_cadastroJaAvaliado_lancaRegraNegocio(StatusEmpresa status) {
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(empresa(3L, "Nova", status)));

        assertThrows(RegraNegocioException.class, () -> empresaService.reprovar(3L, "motivo qualquer", "admin"));
    }

    @Test
    void desativar_aprovada_guardaOMotivo() {
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(empresa(3L, "Nova", StatusEmpresa.APROVADA)));

        EmpresaDetalheResponse resposta = empresaService.desativar(3L, "Empresa encerrou as atividades", "admin");

        assertEquals(StatusEmpresa.DESATIVADA, resposta.status());
        assertEquals("Empresa encerrou as atividades", resposta.motivoStatus());
    }

    @ParameterizedTest
    @EnumSource(value = StatusEmpresa.class, names = {"PENDENTE", "REPROVADA", "DESATIVADA"})
    void desativar_naoAprovada_lancaRegraNegocio(StatusEmpresa status) {
        when(empresaRepository.findById(3L)).thenReturn(Optional.of(empresa(3L, "Nova", status)));

        assertThrows(RegraNegocioException.class, () -> empresaService.desativar(3L, "motivo qualquer", "admin"));
    }

    // ---------- empresa logada ----------

    @Test
    void exigirAprovada_mensagemParaCadaSituacao() {
        Empresa e = empresa(3L, "Nova", StatusEmpresa.APROVADA);
        assertDoesNotThrow(() -> empresaService.exigirAprovada(e));

        e.setStatus(StatusEmpresa.PENDENTE);
        assertEquals(EmpresaService.MENSAGEM_EM_ANALISE,
                assertThrows(EmpresaNaoAprovadaException.class, () -> empresaService.exigirAprovada(e)).getMessage());

        e.setStatus(StatusEmpresa.REPROVADA);
        e.setMotivoStatus("CNPJ inativo na Receita");
        assertEquals(EmpresaService.MENSAGEM_REPROVADA + "CNPJ inativo na Receita",
                assertThrows(EmpresaNaoAprovadaException.class, () -> empresaService.exigirAprovada(e)).getMessage());

        // o motivo da desativação é interno: não aparece para a empresa
        e.setStatus(StatusEmpresa.DESATIVADA);
        e.setMotivoStatus("motivo interno");
        assertEquals(EmpresaService.MENSAGEM_DESATIVADA,
                assertThrows(EmpresaNaoAprovadaException.class, () -> empresaService.exigirAprovada(e)).getMessage());
    }

    @Test
    void empresaLogada_aprovada_devolveAEmpresa() {
        Empresa e = empresa(3L, "Nova", StatusEmpresa.APROVADA);
        when(empresaRepository.findByEmailIgnoreCase("nova@empresa.com")).thenReturn(Optional.of(e));

        assertSame(e, empresaService.empresaLogada("nova@empresa.com"));
    }

    @Test
    void empresaLogada_inexistente_lancaNaoAprovada() {
        when(empresaRepository.findByEmailIgnoreCase("sumiu@empresa.com")).thenReturn(Optional.empty());

        assertThrows(EmpresaNaoAprovadaException.class, () -> empresaService.empresaLogada("sumiu@empresa.com"));
    }

    @Test
    void empresaLogada_desativadaDepoisDoLogin_lancaNaoAprovada() {
        when(empresaRepository.findByEmailIgnoreCase("nova@empresa.com"))
                .thenReturn(Optional.of(empresa(3L, "Nova", StatusEmpresa.DESATIVADA)));

        assertThrows(EmpresaNaoAprovadaException.class, () -> empresaService.empresaLogada("nova@empresa.com"));
    }

    @Test
    void idSeForEmpresa_empresa_devolveOId() {
        when(empresaRepository.findByEmailIgnoreCase("nova@empresa.com"))
                .thenReturn(Optional.of(empresa(3L, "Nova", StatusEmpresa.APROVADA)));

        assertEquals(3L, empresaService.idSeForEmpresa(logado("nova@empresa.com", "ROLE_EMPRESA")));
    }

    @Test
    void idSeForEmpresa_adminOuAluno_devolveNull() {
        assertNull(empresaService.idSeForEmpresa(logado("admin", "ROLE_ADMIN")));
        assertNull(empresaService.idSeForEmpresa(logado("aluno", "ROLE_ALUNO")));
        verifyNoInteractions(empresaRepository);
    }
}
