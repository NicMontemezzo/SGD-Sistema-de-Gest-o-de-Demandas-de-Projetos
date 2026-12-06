package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.TestcontainersConfiguration;
import br.com.uniamerica.sgd.entity.Aluno;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.repository.AlunoRepository;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** CRUD de alunos (coordenação) e a lista de demandas filtrada pelo curso do aluno. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "sgd.jwt.secret=segredo-de-teste-com-pelo-menos-32-bytes")
class AlunoControllerIT {

    // alunos vêm do application-mock.yml (perfil mock)
    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    private static final RequestPostProcessor ANA = user("ana").roles("ALUNO");
    private static final RequestPostProcessor BRUNO = user("bruno").roles("ALUNO");

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AlunoRepository alunoRepository;
    @Autowired private DemandaRepository demandaRepository;
    @Autowired private EmpresaRepository empresaRepository;
    @Autowired private GrupoRepository grupoRepository;

    private Empresa empresa;

    @BeforeEach
    void limpar() {
        grupoRepository.deleteAll();
        demandaRepository.deleteAll();
        empresaRepository.deleteAll();
        alunoRepository.deleteAll();
        Empresa e = new Empresa();
        e.setNome("Acme");
        e.setCnpj("12345678000195");
        empresa = empresaRepository.save(e);
    }

    private ResultActions cadastrar(String login, String curso) throws Exception {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("login", login);
        corpo.put("curso", curso);
        return mockMvc.perform(post("/api/alunos/cadastros").with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(corpo)));
    }

    private Aluno salvarAluno(String login, Curso curso) {
        Aluno a = new Aluno();
        a.setLogin(login);
        a.setNome(login);
        a.setCurso(curso);
        a.setCriadoEm(Instant.now());
        return alunoRepository.save(a);
    }

    private Demanda salvarDemanda(String titulo, Curso... cursos) {
        Demanda d = new Demanda();
        d.setTitulo(titulo);
        d.setDescricao("Descrição");
        d.setEmpresa(empresa);
        d.getCursos().addAll(Set.of(cursos));
        return demandaRepository.save(d);
    }

    // ---------- CRUD (coordenação) ----------

    @Test
    void criar_201ComONomeDaFaculdade() throws Exception {
        cadastrar("ana", "ANALISE_DESENVOLVIMENTO_SISTEMAS")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.login").value("ana"))
                .andExpect(jsonPath("$.nome").value("Ana Souza"))
                .andExpect(jsonPath("$.curso").value("ANALISE_DESENVOLVIMENTO_SISTEMAS"))
                .andExpect(jsonPath("$.versao").value(0));
    }

    @Test
    void criar_repetido_409() throws Exception {
        cadastrar("ana", "DIREITO").andExpect(status().isCreated());

        cadastrar("ANA", "DIREITO").andExpect(status().isConflict());
    }

    @Test
    void criar_alunoForaDaFaculdade_400() throws Exception {
        cadastrar("fantasma", "DIREITO")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Aluno não encontrado na faculdade: fantasma"));
    }

    @Test
    void criar_semCurso_400() throws Exception {
        cadastrar("ana", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value("curso: O curso é obrigatório"));
    }

    @Test
    void criar_comoAluno_403() throws Exception {
        mockMvc.perform(post("/api/alunos/cadastros").with(ANA)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"login\":\"ana\",\"curso\":\"DIREITO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listar_filtraPorBuscaECurso() throws Exception {
        salvarAluno("ana", Curso.DIREITO);
        salvarAluno("bruno", Curso.ENGENHARIA_SOFTWARE);

        mockMvc.perform(get("/api/alunos/cadastros").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/alunos/cadastros").param("curso", "DIREITO").with(ADMIN))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].login").value("ana"));
        mockMvc.perform(get("/api/alunos/cadastros").param("busca", "BRU").with(ADMIN))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].login").value("bruno"));
    }

    @Test
    void atualizar_trocaOCursoEVersaoAntiga409() throws Exception {
        Aluno ana = salvarAluno("ana", Curso.DIREITO);
        String corpo = "{\"login\":\"ana\",\"curso\":\"ENGENHARIA_SOFTWARE\",\"versao\":0}";

        mockMvc.perform(put("/api/alunos/cadastros/" + ana.getId()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curso").value("ENGENHARIA_SOFTWARE"))
                .andExpect(jsonPath("$.versao").value(1));

        // a mesma versão de novo: alguém já gravou antes
        mockMvc.perform(put("/api/alunos/cadastros/" + ana.getId()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
    }

    @Test
    void excluir_204E404Depois() throws Exception {
        Aluno ana = salvarAluno("ana", Curso.DIREITO);

        mockMvc.perform(delete("/api/alunos/cadastros/" + ana.getId()).with(ADMIN))
                .andExpect(status().isNoContent());
        assertFalse(alunoRepository.existsById(ana.getId()));

        mockMvc.perform(get("/api/alunos/cadastros/" + ana.getId()).with(ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void faculdade_marcaQuemJaTemCurso() throws Exception {
        salvarAluno("ana", Curso.DIREITO);

        mockMvc.perform(get("/api/alunos/faculdade").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.login == 'ana')].cadastrado").value(true))
                .andExpect(jsonPath("$[?(@.login == 'bruno')].cadastrado").value(false));
    }

    // ---------- o aluno só vê as demandas do curso dele ----------

    @Test
    void meuCurso_comESemCadastro() throws Exception {
        salvarAluno("ana", Curso.DIREITO);

        mockMvc.perform(get("/api/alunos/meu-curso").with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curso").value("DIREITO"));
        mockMvc.perform(get("/api/alunos/meu-curso").with(BRUNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curso").isEmpty());
    }

    @Test
    void demandas_alunoVeSoAsDoCursoDele() throws Exception {
        salvarAluno("ana", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS);
        salvarDemanda("App de ADS", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS);
        salvarDemanda("ADS e Direito", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS, Curso.DIREITO);
        salvarDemanda("Só de Direito", Curso.DIREITO);
        salvarDemanda("Sem curso marcado");

        mockMvc.perform(get("/api/demandas").with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].titulo").value(
                        org.hamcrest.Matchers.containsInAnyOrder("App de ADS", "ADS e Direito")));

        // a coordenação continua vendo todas
        mockMvc.perform(get("/api/demandas").with(ADMIN))
                .andExpect(jsonPath("$.totalElements").value(4));
    }

    @Test
    void demandas_alunoSemCursoNaoVeNenhuma() throws Exception {
        salvarDemanda("App de ADS", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS);

        mockMvc.perform(get("/api/demandas").with(BRUNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void demanda_deOutroCurso_404ParaOAluno() throws Exception {
        salvarAluno("ana", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS);
        Demanda direito = salvarDemanda("Só de Direito", Curso.DIREITO);
        Demanda ads = salvarDemanda("App de ADS", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS);

        mockMvc.perform(get("/api/demandas/" + direito.getId()).with(ANA)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/demandas/" + ads.getId()).with(ANA)).andExpect(status().isOk());
    }

    @Test
    void grupo_demandaDeOutroCurso_400() throws Exception {
        salvarAluno("ana", Curso.ANALISE_DESENVOLVIMENTO_SISTEMAS);
        Demanda direito = salvarDemanda("Só de Direito", Curso.DIREITO);
        String corpo = objectMapper.writeValueAsString(
                Map.of("demandaId", direito.getId(), "nome", "Grupo Alfa", "membros", List.of("bruno")));

        mockMvc.perform(post("/api/grupos").with(ANA).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Esta demanda não é do seu curso"));
    }
}
