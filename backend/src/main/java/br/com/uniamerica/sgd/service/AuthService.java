package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.client.FaculdadeGateway;
import br.com.uniamerica.sgd.client.UsuarioFaculdade;
import br.com.uniamerica.sgd.dto.LoginRequest;
import br.com.uniamerica.sgd.dto.LoginResponse;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.exception.CredenciaisInvalidasException;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import br.com.uniamerica.sgd.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Login híbrido: primeiro procura uma empresa cadastrada no SGD pelo e-mail; se não achar,
 * pergunta à API da faculdade (ADMIN e ALUNO).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    static final String MENSAGEM_CREDENCIAIS_INVALIDAS = "Login ou senha inválidos";

    private final FaculdadeGateway faculdadeGateway;
    private final JwtUtil jwtUtil;
    private final EmpresaRepository empresaRepository;
    private final EmpresaService empresaService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Optional<Empresa> empresa = request.login().contains("@")
                ? empresaRepository.findByEmailIgnoreCase(request.login().trim())
                : Optional.empty();
        if (empresa.isPresent()) {
            return loginEmpresa(empresa.get(), request.senha());
        }

        UsuarioFaculdade usuario = faculdadeGateway.autenticar(request.login(), request.senha());
        String token = jwtUtil.gerarToken(usuario);
        log.info("Login autorizado para {} ({})", usuario.login(), usuario.perfil());
        return new LoginResponse(token, usuario.nome(), usuario.perfil());
    }

    private LoginResponse loginEmpresa(Empresa empresa, String senha) {
        if (empresa.getSenhaHash() == null || !passwordEncoder.matches(senha, empresa.getSenhaHash())) {
            log.warn("Senha errada para a empresa {}", empresa.getId());
            throw new CredenciaisInvalidasException(MENSAGEM_CREDENCIAIS_INVALIDAS);
        }
        // só depois de a senha conferir: quem não sabe a senha não descobre a situação do cadastro
        empresaService.exigirAprovada(empresa);

        String token = jwtUtil.gerarToken(empresa.getEmail(), empresa.getNome(), Perfil.EMPRESA);
        log.info("Login autorizado para a empresa {} ({})", empresa.getId(), Perfil.EMPRESA);
        return new LoginResponse(token, empresa.getNome(), Perfil.EMPRESA);
    }
}
