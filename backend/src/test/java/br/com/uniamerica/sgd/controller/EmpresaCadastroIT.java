package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.DemandaTestData;
import br.com.uniamerica.sgd.TestcontainersConfiguration;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Perfil EMPRESA de ponta a ponta, com JWT de verdade. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
        "sgd.jwt.secret=segredo-de-teste-com-pelo-menos-32-bytes",
        "sgd.grupos.verificacao-prazo-ms=3600000"
})
class EmpresaCadastroIT {

    private static final String DOMINIO = "@empresa-it.com";
    private static final String SENHA = "senhaforte123";
    // CNPJs com dígitos verificadores válidos
    private static final String CNPJ_A = "11444777000161";
    private static final String CNPJ_B = "11222333000181";
    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    private static final RequestPostProcessor ALUNO = user("aluno").roles("ALUNO");

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EmpresaRepository empresaRepository;
    @Autowired private DemandaRepository demandaRepository;
    @Autowired private GrupoRepository grupoRepository;

    @BeforeEach
    @AfterEach
    void limpar() {
        grupoRepository.deleteAll();
        demandaRepository.deleteAll();
        // só as empresas deste teste
        empresaRepository.findAll().stream()
                .filter(e -> e.getEmail() != null && e.getEmail().endsWith(DOMINIO))
                .forEach(empresaRepository::delete);
    }

    // ---------- apoio ----------

    private Map<String, Object> cadastro(String email, String cnpj) {
        Map<String, Object> dados = new HashMap<>();
        dados.put("nome", "Empresa " + email);
        dados.put("cnpj", cnpj);
        dados.put("responsavel", "Maria Souza");
        dados.put("email", email);
        dados.put("telefone", "(45) 99999-8888");
        dados.put("senha", SENHA);
        return dados;
    }

    private ResultActions cadastrar(Map<String, Object> dados) throws Exception {
        return mockMvc.perform(post("/api/empresas/cadastro")
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(dados)));
    }

    private long cadastrarEAprovar(String email, String cnpj) throws Exception {
        String json = cadastrar(cadastro(email, cnpj)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();
        mockMvc.perform(patch("/api/empresas/" + id + "/aprovar").with(ADMIN)).andExpect(status().isOk());
        return id;
    }

    private ResultActions login(String login, String senha) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("login", login, "senha", senha))));
    }

    private String token(String email) throws Exception {
        String json = login(email, SENHA).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("token").asText();
    }

    private MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder req, String token) {
        return req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private long criarDemanda(long empresaId, String titulo) throws Exception {
        Map<String, Object> dados = DemandaTestData.formularioCompleto(Map.of("titulo", titulo,
                "descricao", "Descrição da demanda", "empresaId", empresaId));
        String json = mockMvc.perform(post("/api/demandas").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private ResultActions motivo(String acao, long id, String motivo) throws Exception {
        return mockMvc.perform(patch("/api/empresas/" + id + "/" + acao).with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("motivo", motivo))));
    }

    // ---------- cadastro e aprovação ----------

    @Test
    void cadastroPublico_ficaPendente_eSoEntraDepoisDeAprovado() throws Exception {
        String email = "contato" + DOMINIO;
        String json = cadastrar(cadastro(email, CNPJ_A))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.cnpj").value("11.444.777/0001-61"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();

        // pendente: senha certa, mas 403 com a explicação
        login(email, SENHA)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("em análise")));
        // não aparece no formulário de demanda enquanto não for aprovada
        mockMvc.perform(get("/api/empresas").with(ALUNO))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) id))));
        mockMvc.perform(get("/api/empresas/cadastros").param("status", "PENDENTE").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) id)));

        mockMvc.perform(patch("/api/empresas/" + id + "/aprovar").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADA"))
                .andExpect(jsonPath("$.avaliadaPor").value("admin"));

        login(email.toUpperCase(), SENHA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("EMPRESA"))
                .andExpect(jsonPath("$.token").exists());
        mockMvc.perform(get("/api/empresas").with(ALUNO))
                .andExpect(jsonPath("$[*].id", hasItem((int) id)));
    }

    @Test
    void cadastroInvalido_400ComOsCampos() throws Exception {
        Map<String, Object> dados = cadastro("invalido" + DOMINIO, "11444777000100");
        dados.put("senha", "curta");
        dados.put("telefone", "abc");

        cadastrar(dados)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("CNPJ inválido"))))
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("senha"))))
                .andExpect(jsonPath("$.details[*]", hasItem(containsString("Telefone inválido"))));
    }

    @Test
    void cadastroRepetido_409() throws Exception {
        cadastrar(cadastro("primeira" + DOMINIO, CNPJ_A)).andExpect(status().isCreated());

        cadastrar(cadastro("segunda" + DOMINIO, "11.444.777/0001-61"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("CNPJ")));
        cadastrar(cadastro("PRIMEIRA" + DOMINIO, CNPJ_B))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("e-mail")));
    }

    @Test
    void reprovada_veOMotivoAoTentarEntrar() throws Exception {
        String email = "reprovada" + DOMINIO;
        String json = cadastrar(cadastro(email, CNPJ_A)).andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();

        motivo("reprovar", id, "").andExpect(status().isBadRequest());
        motivo("reprovar", id, "Os dados não conferem com a Receita").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPROVADA"));

        login(email, SENHA)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("Os dados não conferem com a Receita")));
        login(email, "senha-errada").andExpect(status().isUnauthorized());
    }

    @Test
    void desativada_perdeOAcessoNaHora_mesmoComTokenValido() throws Exception {
        String email = "desativada" + DOMINIO;
        long id = cadastrarEAprovar(email, CNPJ_A);
        String token = token(email);
        mockMvc.perform(comToken(get("/api/demandas"), token)).andExpect(status().isOk());

        motivo("desativar", id, "Contrato com a faculdade encerrado").andExpect(status().isOk());

        mockMvc.perform(comToken(get("/api/demandas"), token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", not(containsString("Contrato"))));
        login(email, SENHA).andExpect(status().isForbidden());

        // a coordenação pode reativar
        mockMvc.perform(patch("/api/empresas/" + id + "/aprovar").with(ADMIN)).andExpect(status().isOk());
        login(email, SENHA).andExpect(status().isOk());
    }

    @Test
    void soACoordenacaoAvaliaCadastros() throws Exception {
        mockMvc.perform(get("/api/empresas/cadastros").with(ALUNO)).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/empresas/1/aprovar").with(ALUNO)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/empresas/cadastros")).andExpect(status().isUnauthorized());
    }

    @Test
    void naoCriaDemandaParaEmpresaPendente() throws Exception {
        String json = cadastrar(cadastro("pendente" + DOMINIO, CNPJ_A)).andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(json).get("id").asLong();

        mockMvc.perform(post("/api/demandas").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DemandaTestData.formularioCompleto(
                                Map.of("titulo", "Sistema novo", "descricao", "Descrição", "empresaId", id)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A empresa não está aprovada pela coordenação"));
    }

    // ---------- o que a empresa faz depois de entrar ----------

    @Test
    void empresaAprovada_criaDemandaQueEntraNaListaComONomeDela() throws Exception {
        String emailA = "a" + DOMINIO;
        long empresaA = cadastrarEAprovar(emailA, CNPJ_A);
        long empresaB = cadastrarEAprovar("b" + DOMINIO, CNPJ_B);
        String tokenA = token(emailA);

        // tenta criar para a empresa B e já encerrada: vale a empresa do token, e a demanda entra disponível
        String corpo = objectMapper.writeValueAsString(DemandaTestData.formularioCompleto(Map.of(
                "titulo", "Sistema pedido pela empresa", "descricao", "Problema da empresa A",
                "empresaId", empresaB, "situacao", "ENCERRADA")));
        long id = objectMapper.readTree(mockMvc.perform(comToken(post("/api/demandas"), tokenA)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.empresaId").value(empresaA))
                .andExpect(jsonPath("$.situacao").value("DISPONIVEL"))
                .andExpect(jsonPath("$.criadaPelaEmpresa").value(true))
                .andExpect(jsonPath("$.cidade").value("Foz do Iguaçu"))
                .andExpect(jsonPath("$.cursos.length()").value(2))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        // a coordenação e os alunos já veem a demanda na lista, com a empresa que a criou
        mockMvc.perform(get("/api/demandas").with(ALUNO).param("situacao", "DISPONIVEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + id + ")].empresaNome").value(hasItem("Empresa " + emailA)));

        // editar e excluir continua só com a coordenação
        mockMvc.perform(comToken(delete("/api/demandas/" + id), tokenA)).andExpect(status().isForbidden());
    }

    @Test
    void empresaDesativadaDepoisDoLogin_naoCriaDemanda() throws Exception {
        String email = "a" + DOMINIO;
        long empresa = cadastrarEAprovar(email, CNPJ_A);
        String tokenA = token(email);
        motivo("desativar", empresa, "Encerrou a parceria").andExpect(status().isOk());

        mockMvc.perform(comToken(post("/api/demandas"), tokenA).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(DemandaTestData.formularioCompleto(
                                Map.of("titulo", "Sistema novo", "descricao", "Descrição")))))
                .andExpect(status().isForbidden());
        assertEquals(0, demandaRepository.count());
    }

    @Test
    void empresa_veSoAsPropriasDemandas_eRespondeOsPedidosDosGrupos() throws Exception {
        String emailA = "a" + DOMINIO;
        String emailB = "b" + DOMINIO;
        long empresaA = cadastrarEAprovar(emailA, CNPJ_A);
        long empresaB = cadastrarEAprovar(emailB, CNPJ_B);
        long demandaA = criarDemanda(empresaA, "Sistema da empresa A");
        long demandaB = criarDemanda(empresaB, "Sistema da empresa B");
        String tokenA = token(emailA);
        String tokenB = token(emailB);

        // a EMPRESA só recebe as próprias, mesmo filtrando outra
        mockMvc.perform(comToken(get("/api/demandas").param("empresaId", String.valueOf(empresaB)), tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(demandaA));
        mockMvc.perform(comToken(get("/api/demandas/" + demandaB), tokenA)).andExpect(status().isNotFound());
        mockMvc.perform(comToken(get("/api/demandas/" + demandaA), tokenA)).andExpect(status().isOk());

        // a empresa não vê a fila da coordenação
        mockMvc.perform(comToken(get("/api/grupos"), tokenA)).andExpect(status().isForbidden());

        // pedido ainda não aprovado: a empresa não vê
        String pedido = objectMapper.writeValueAsString(
                Map.of("demandaId", demandaA, "nome", "Grupo Alfa", "membros", List.of("ana")));
        JsonNode grupo = objectMapper.readTree(mockMvc.perform(post("/api/grupos").with(ALUNO)
                        .contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long grupoId = grupo.get("id").asLong();
        mockMvc.perform(comToken(get("/api/grupos/empresa"), tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(comToken(patch("/api/grupos/" + grupoId + "/recusar"), tokenA))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/grupos/" + grupoId + "/aprovar").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"prazoMinutos\":1440}"))
                .andExpect(status().isOk());

        mockMvc.perform(comToken(get("/api/grupos/empresa"), tokenA))
                .andExpect(jsonPath("$[0].id").value(grupoId))
                .andExpect(jsonPath("$[0].status").value("AGUARDANDO_DEMANDANTE"));
        mockMvc.perform(comToken(get("/api/grupos/empresa"), tokenB))
                .andExpect(jsonPath("$.length()").value(0));
        // a empresa B não responde pelo pedido da A
        mockMvc.perform(comToken(patch("/api/grupos/" + grupoId + "/confirmar"), tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(comToken(patch("/api/grupos/" + grupoId + "/confirmar"), tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));
        mockMvc.perform(comToken(get("/api/demandas/" + demandaA), tokenA))
                .andExpect(jsonPath("$.situacao").value("ATRIBUIDA"));
    }

    @Test
    void alunoEAdminNaoUsamATelaDaEmpresa() throws Exception {
        mockMvc.perform(get("/api/grupos/empresa").with(ALUNO)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/grupos/empresa").with(ADMIN)).andExpect(status().isForbidden());
    }

    @Test
    void empresasAntigasContinuamAprovadasESemLogin() {
        List<Empresa> antigas = empresaRepository.findAll().stream().filter(e -> e.getEmail() == null).toList();
        antigas.forEach(e -> assertEquals(StatusEmpresa.APROVADA, e.getStatus()));
    }
}
