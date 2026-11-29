package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.CadastroEmpresaRequest;
import br.com.uniamerica.sgd.dto.EmpresaDetalheResponse;
import br.com.uniamerica.sgd.dto.EmpresaResponse;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.EmpresaNaoAprovadaException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.exception.RegraNegocioException;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmpresaService {

    static final String MENSAGEM_CNPJ_REPETIDO = "Já existe uma empresa cadastrada com este CNPJ";
    static final String MENSAGEM_EMAIL_REPETIDO = "Já existe uma empresa cadastrada com este e-mail";
    static final String MENSAGEM_EM_ANALISE =
            "O cadastro da sua empresa ainda está em análise pela coordenação. Aguarde a aprovação.";
    static final String MENSAGEM_REPROVADA = "O cadastro da sua empresa foi reprovado pela coordenação. Motivo: ";
    // o motivo da desativação é interno: a empresa só sabe que precisa procurar a faculdade
    static final String MENSAGEM_DESATIVADA =
            "O acesso da sua empresa foi desativado. Entre em contato com a coordenação.";

    private static final String ROLE_EMPRESA = "ROLE_" + Perfil.EMPRESA.name();

    private final EmpresaRepository empresaRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    /** Empresas para o formulário de demanda: só as aprovadas. */
    @Transactional(readOnly = true)
    public List<EmpresaResponse> listar() {
        List<EmpresaResponse> empresas = empresaRepository.findAllByStatusOrderByNomeAsc(StatusEmpresa.APROVADA)
                .stream()
                .map(EmpresaResponse::from)
                .toList();
        log.info("{} empresas listadas", empresas.size());
        return empresas;
    }

    @Transactional(readOnly = true)
    public Empresa buscarPorId(Long id) {
        return empresaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa " + id + " não encontrada"));
    }

    /** Cadastro público: a empresa fica PENDENTE e só entra depois que a coordenação aprovar. */
    @Transactional
    public EmpresaDetalheResponse cadastrar(CadastroEmpresaRequest request) {
        String cnpj = formatarCnpj(request.cnpj());
        String email = request.email().trim().toLowerCase();
        log.info("Pedido de cadastro da empresa '{}' ({})", request.nome(), cnpj);

        if (empresaRepository.existsByCnpj(cnpj)) {
            throw new ConflitoException(MENSAGEM_CNPJ_REPETIDO);
        }
        if (empresaRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflitoException(MENSAGEM_EMAIL_REPETIDO);
        }

        Empresa empresa = new Empresa();
        empresa.setNome(request.nome().trim());
        empresa.setCnpj(cnpj);
        empresa.setResponsavel(request.responsavel().trim());
        empresa.setEmail(email);
        empresa.setTelefone(request.telefone().trim());
        empresa.setSenhaHash(passwordEncoder.encode(request.senha()));
        empresa.setStatus(StatusEmpresa.PENDENTE);
        empresa.setCadastradaEm(clock.instant());

        Empresa salva = empresaRepository.save(empresa);
        log.info("Empresa {} cadastrada; aguardando a coordenação", salva.getId());
        return EmpresaDetalheResponse.from(salva);
    }

    /** Cadastros para a coordenação; sem filtro, todos. Os pendentes mais antigos primeiro. */
    @Transactional(readOnly = true)
    public List<EmpresaDetalheResponse> listarCadastros(List<StatusEmpresa> status) {
        List<StatusEmpresa> filtro = status == null || status.isEmpty() ? List.of(StatusEmpresa.values()) : status;
        // no PostgreSQL, em ordem crescente os nulos (empresas de antes do cadastro pelo site) já ficam por último
        Sort ordem = Sort.by(Sort.Order.asc("cadastradaEm"), Sort.Order.asc("nome"));
        return empresaRepository.findByStatusIn(filtro, ordem).stream().map(EmpresaDetalheResponse::from).toList();
    }

    /** Aprova o cadastro, ou reativa uma empresa reprovada ou desativada. */
    @Transactional
    public EmpresaDetalheResponse aprovar(Long id, String avaliador) {
        Empresa empresa = buscarPorId(id);
        if (empresa.getStatus() == StatusEmpresa.APROVADA) {
            throw new RegraNegocioException("Esta empresa já está aprovada");
        }
        avaliar(empresa, StatusEmpresa.APROVADA, null, avaliador);
        return EmpresaDetalheResponse.from(empresa);
    }

    @Transactional
    public EmpresaDetalheResponse reprovar(Long id, String motivo, String avaliador) {
        Empresa empresa = buscarPorId(id);
        exigirStatus(empresa, Set.of(StatusEmpresa.PENDENTE), "Só um cadastro em análise pode ser reprovado");
        avaliar(empresa, StatusEmpresa.REPROVADA, motivo, avaliador);
        return EmpresaDetalheResponse.from(empresa);
    }

    /** A empresa deixa de entrar no sistema; as demandas dela continuam como estão. */
    @Transactional
    public EmpresaDetalheResponse desativar(Long id, String motivo, String avaliador) {
        Empresa empresa = buscarPorId(id);
        exigirStatus(empresa, Set.of(StatusEmpresa.APROVADA), "Só uma empresa aprovada pode ser desativada");
        avaliar(empresa, StatusEmpresa.DESATIVADA, motivo, avaliador);
        return EmpresaDetalheResponse.from(empresa);
    }

    /**
     * Empresa dona do token. Confere o status a cada requisição: o token continua válido por até 1 h
     * depois de uma desativação, mas a empresa já perde o acesso.
     */
    @Transactional(readOnly = true)
    public Empresa empresaLogada(String email) {
        Empresa empresa = empresaRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new EmpresaNaoAprovadaException(MENSAGEM_DESATIVADA));
        exigirAprovada(empresa);
        return empresa;
    }

    /** Id da empresa logada, ou null se quem está logado é ADMIN ou ALUNO. */
    @Transactional(readOnly = true)
    public Long idSeForEmpresa(Authentication auth) {
        boolean ehEmpresa = auth.getAuthorities().stream().anyMatch(a -> ROLE_EMPRESA.equals(a.getAuthority()));
        return ehEmpresa ? empresaLogada(auth.getName()).getId() : null;
    }

    /** Barra o login (e o uso do token) de quem não está APROVADA, com uma mensagem para cada caso. */
    public void exigirAprovada(Empresa empresa) {
        switch (empresa.getStatus()) {
            case APROVADA -> { /* pode entrar */ }
            case PENDENTE -> throw new EmpresaNaoAprovadaException(MENSAGEM_EM_ANALISE);
            case REPROVADA -> throw new EmpresaNaoAprovadaException(MENSAGEM_REPROVADA + empresa.getMotivoStatus());
            case DESATIVADA -> throw new EmpresaNaoAprovadaException(MENSAGEM_DESATIVADA);
        }
    }

    /** 12345678000195 ou 12.345.678/0001-95 → 12.345.678/0001-95 (o formato das empresas que já existem). */
    static String formatarCnpj(String cnpj) {
        String d = cnpj.replaceAll("\\D", "");
        return d.substring(0, 2) + "." + d.substring(2, 5) + "." + d.substring(5, 8) + "/"
                + d.substring(8, 12) + "-" + d.substring(12, 14);
    }

    private void avaliar(Empresa empresa, StatusEmpresa status, String motivo, String avaliador) {
        empresa.setStatus(status);
        empresa.setMotivoStatus(motivo == null ? null : motivo.trim());
        empresa.setAvaliadaPor(avaliador);
        empresa.setAvaliadaEm(clock.instant());
        log.info("Empresa {} agora está {} (por {})", empresa.getId(), status, avaliador);
    }

    private static void exigirStatus(Empresa empresa, Set<StatusEmpresa> permitidos, String mensagem) {
        if (!permitidos.contains(empresa.getStatus())) {
            throw new RegraNegocioException(mensagem);
        }
    }
}
