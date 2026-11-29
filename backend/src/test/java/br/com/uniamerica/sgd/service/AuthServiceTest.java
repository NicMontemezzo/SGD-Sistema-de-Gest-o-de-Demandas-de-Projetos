package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.client.FaculdadeGateway;
import br.com.uniamerica.sgd.client.UsuarioFaculdade;
import br.com.uniamerica.sgd.dto.LoginRequest;
import br.com.uniamerica.sgd.dto.LoginResponse;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.exception.EmpresaNaoAprovadaException;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import br.com.uniamerica.sgd.exception.CredenciaisInvalidasException;
import br.com.uniamerica.sgd.exception.ServicoExternoIndisponivelException;
import br.com.uniamerica.sgd.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private FaculdadeGateway faculdadeGateway;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private EmpresaService empresaService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void deveLogarAdminEDevolverTokenComPerfilADMIN() {
        UsuarioFaculdade admin = new UsuarioFaculdade("admin", "Administrador", Perfil.ADMIN);
        when(faculdadeGateway.autenticar("admin", "admin123")).thenReturn(admin);
        when(jwtUtil.gerarToken(admin)).thenReturn("token-admin");

        LoginResponse resposta = authService.login(new LoginRequest("admin", "admin123"));

        assertEquals("token-admin", resposta.token());
        assertEquals("Administrador", resposta.nome());
        assertEquals(Perfil.ADMIN, resposta.perfil());
    }

    @Test
    void deveLogarAlunoEDevolverPerfilALUNO() {
        UsuarioFaculdade aluno = new UsuarioFaculdade("ra123", "Aluno Teste", Perfil.ALUNO);
        when(faculdadeGateway.autenticar("ra123", "senha")).thenReturn(aluno);
        when(jwtUtil.gerarToken(aluno)).thenReturn("token-aluno");

        LoginResponse resposta = authService.login(new LoginRequest("ra123", "senha"));

        assertEquals(Perfil.ALUNO, resposta.perfil());
        assertEquals("token-aluno", resposta.token());
    }

    @Test
    void deveLancarCredenciaisInvalidasQuandoGatewayLanca() {
        when(faculdadeGateway.autenticar("admin", "errada"))
                .thenThrow(new CredenciaisInvalidasException("login ou senha inválidos"));

        assertThrows(CredenciaisInvalidasException.class,
                () -> authService.login(new LoginRequest("admin", "errada")));
        verify(jwtUtil, never()).gerarToken(any());
    }

    @Test
    void deveLancarServicoExternoIndisponivelQuandoApiFora() {
        when(faculdadeGateway.autenticar("admin", "admin123"))
                .thenThrow(new ServicoExternoIndisponivelException("API da faculdade fora do ar"));

        assertThrows(ServicoExternoIndisponivelException.class,
                () -> authService.login(new LoginRequest("admin", "admin123")));
        verify(jwtUtil, never()).gerarToken(any());
    }

    // ---------- login da EMPRESA (cadastrada no próprio SGD) ----------

    private Empresa empresa(StatusEmpresa status) {
        Empresa e = new Empresa();
        e.setId(7L);
        e.setNome("Tech Iguaçu");
        e.setEmail("contato@techiguacu.com");
        e.setSenhaHash("$2a$hash");
        e.setStatus(status);
        return e;
    }

    @Test
    void deveLogarEmpresaAprovadaPeloEmailComPerfilEMPRESA() {
        when(empresaRepository.findByEmailIgnoreCase("contato@techiguacu.com"))
                .thenReturn(Optional.of(empresa(StatusEmpresa.APROVADA)));
        when(passwordEncoder.matches("senhaforte123", "$2a$hash")).thenReturn(true);
        when(jwtUtil.gerarToken("contato@techiguacu.com", "Tech Iguaçu", Perfil.EMPRESA)).thenReturn("token-empresa");

        LoginResponse resposta = authService.login(new LoginRequest(" contato@techiguacu.com ", "senhaforte123"));

        assertEquals("token-empresa", resposta.token());
        assertEquals("Tech Iguaçu", resposta.nome());
        assertEquals(Perfil.EMPRESA, resposta.perfil());
        verify(faculdadeGateway, never()).autenticar(anyString(), anyString());
    }

    @Test
    void empresaComSenhaErrada_lancaCredenciaisInvalidasSemContarASituacao() {
        when(empresaRepository.findByEmailIgnoreCase("contato@techiguacu.com"))
                .thenReturn(Optional.of(empresa(StatusEmpresa.PENDENTE)));
        when(passwordEncoder.matches("errada", "$2a$hash")).thenReturn(false);

        CredenciaisInvalidasException ex = assertThrows(CredenciaisInvalidasException.class,
                () -> authService.login(new LoginRequest("contato@techiguacu.com", "errada")));
        assertEquals(AuthService.MENSAGEM_CREDENCIAIS_INVALIDAS, ex.getMessage());
        verify(empresaService, never()).exigirAprovada(any());
    }

    @Test
    void empresaSemSenha_naoEntra() {
        Empresa semSenha = empresa(StatusEmpresa.APROVADA);
        semSenha.setSenhaHash(null);
        when(empresaRepository.findByEmailIgnoreCase("contato@techiguacu.com")).thenReturn(Optional.of(semSenha));

        assertThrows(CredenciaisInvalidasException.class,
                () -> authService.login(new LoginRequest("contato@techiguacu.com", "qualquer")));
    }

    @Test
    void empresaNaoAprovada_naoRecebeToken() {
        Empresa pendente = empresa(StatusEmpresa.PENDENTE);
        when(empresaRepository.findByEmailIgnoreCase("contato@techiguacu.com")).thenReturn(Optional.of(pendente));
        when(passwordEncoder.matches("senhaforte123", "$2a$hash")).thenReturn(true);
        doThrow(new EmpresaNaoAprovadaException("em análise")).when(empresaService).exigirAprovada(pendente);

        assertThrows(EmpresaNaoAprovadaException.class,
                () -> authService.login(new LoginRequest("contato@techiguacu.com", "senhaforte123")));
        verify(jwtUtil, never()).gerarToken(anyString(), anyString(), any());
    }

    @Test
    void emailQueNaoEDeEmpresa_perguntaAApiDaFaculdade() {
        UsuarioFaculdade professor = new UsuarioFaculdade("prof@uniamerica.br", "Professor", Perfil.ADMIN);
        when(empresaRepository.findByEmailIgnoreCase("prof@uniamerica.br")).thenReturn(Optional.empty());
        when(faculdadeGateway.autenticar("prof@uniamerica.br", "senha")).thenReturn(professor);
        when(jwtUtil.gerarToken(professor)).thenReturn("token-prof");

        LoginResponse resposta = authService.login(new LoginRequest("prof@uniamerica.br", "senha"));

        assertEquals(Perfil.ADMIN, resposta.perfil());
    }
}
