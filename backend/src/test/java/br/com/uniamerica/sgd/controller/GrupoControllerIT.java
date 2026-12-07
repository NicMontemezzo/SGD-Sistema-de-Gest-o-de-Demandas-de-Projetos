package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.DemandaTestData;
import br.com.uniamerica.sgd.TestcontainersConfiguration;
import br.com.uniamerica.sgd.entity.Aluno;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import br.com.uniamerica.sgd.repository.AlunoRepository;
import br.com.uniamerica.sgd.repository.DemandaRepository;
import br.com.uniamerica.sgd.repository.EmpresaRepository;
import br.com.uniamerica.sgd.repository.GrupoRepository;
import br.com.uniamerica.sgd.service.GrupoService;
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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Fluxo de grupos de ponta a ponta. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {
        "sgd.jwt.secret=segredo-de-teste-com-pelo-menos-32-bytes",
        // agendamento parado: o teste chama a expiração
        "sgd.grupos.verificacao-prazo-ms=3600000"
})
class GrupoControllerIT {

    // alunos e admin vêm do application-mock.yml (perfil mock)
    private static final RequestPostProcessor LIDER = user("aluno").roles("ALUNO");
    private static final RequestPostProcessor ANA = user("ana").roles("ALUNO");
    private static final RequestPostProcessor CARLA = user("carla").roles("ALUNO");
    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    // o líder só pede demandas do curso dele
    private static final Curso CURSO = Curso.ENGENHARIA_SOFTWARE;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private GrupoRepository grupoRepository;
    @Autowired private DemandaRepository demandaRepository;
    @Autowired private EmpresaRepository empresaRepository;
    @Autowired private AlunoRepository alunoRepository;
    @Autowired private GrupoService grupoService;

    private Demanda demanda;

    @BeforeEach
    void limpar() {
        grupoRepository.deleteAll();
        demandaRepository.deleteAll();
        empresaRepository.deleteAll();
        alunoRepository.deleteAll();
        for (String login : List.of("aluno", "ana", "carla")) {
            Aluno a = new Aluno();
            a.setLogin(login);
            a.setNome(login);
            a.setCurso(CURSO);
            a.setCriadoEm(Instant.now());
            alunoRepository.save(a);
        }
        Empresa empresa = new Empresa();
        empresa.setNome("Acme");
        empresa.setCnpj("12345678000195");
        empresa = empresaRepository.save(empresa);

        Demanda d = new Demanda();
        d.setTitulo("Sistema de estoque");
        d.setDescricao("Descrição");
        d.getCursos().add(CURSO);
        d.setEmpresa(empresa);
        demanda = demandaRepository.save(d);
    }

    private ResultActions pedir(RequestPostProcessor aluno, Long demandaId, List<String> membros) throws Exception {
        String body = objectMapper.writeValueAsString(
                Map.of("demandaId", demandaId, "nome", "Grupo Alfa", "membros", membros));
        return mockMvc.perform(post("/api/grupos").with(aluno).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Long pedirEPegarId() throws Exception {
        String json = pedir(LIDER, demanda.getId(), List.of("ana", "bruno"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    private ResultActions aprovar(Long grupoId, Object prazoMinutos) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("prazoMinutos", prazoMinutos));
        return mockMvc.perform(patch("/api/grupos/" + grupoId + "/aprovar").with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private SituacaoDemanda situacaoDaDemanda() {
        return demandaRepository.findById(demanda.getId()).orElseThrow().getSituacao();
    }

    // ---------- aluno ----------

    @Test
    void alunos_listaColegasSemOProprioEMarcaQuemEstaEmGrupo() throws Exception {
        pedirEPegarId();

        mockMvc.perform(get("/api/alunos").with(CARLA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.login == 'carla')]").isEmpty())
                .andExpect(jsonPath("$[?(@.login == 'ana')].emGrupo").value(true))
                .andExpect(jsonPath("$[?(@.login == 'aluno')].emGrupo").value(true))
                .andExpect(jsonPath("$[?(@.login == 'diego')].emGrupo").value(false));
    }

    @Test
    void pedir_criaGrupoComLiderEDemandaFicaEmAnalise() throws Exception {
        pedir(LIDER, demanda.getId(), List.of("ana", "bruno"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.liderLogin").value("aluno"))
                .andExpect(jsonPath("$.liderNome").value("Lucas Pereira"))
                .andExpect(jsonPath("$.membros.length()").value(2))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_ADMIN"));

        assertEquals(SituacaoDemanda.EM_ANALISE, situacaoDaDemanda());
    }

    @Test
    void pedir_segundaDemanda_409() throws Exception {
        pedirEPegarId();
        Demanda outra = new Demanda();
        outra.setTitulo("Outra demanda");
        outra.setDescricao("Descrição");
        outra.getCursos().add(CURSO);
        outra.setEmpresa(demanda.getEmpresa());
        outra = demandaRepository.save(outra);

        pedir(LIDER, outra.getId(), List.of("carla")).andExpect(status().isConflict());
        // um membro do grupo também não pode liderar outro pedido
        pedir(ANA, outra.getId(), List.of("carla")).andExpect(status().isConflict());
    }

    @Test
    void pedir_demandaJaEscolhida_409() throws Exception {
        pedirEPegarId();

        pedir(CARLA, demanda.getId(), List.of("diego"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Esta demanda já foi escolhida por outro grupo"));
    }

    @Test
    void pedir_semColegas_400() throws Exception {
        pedir(LIDER, demanda.getId(), List.of()).andExpect(status().isBadRequest());
    }

    @Test
    void pedir_comoAdmin_403() throws Exception {
        pedir(ADMIN, demanda.getId(), List.of("ana")).andExpect(status().isForbidden());
    }

    @Test
    void meu_semGrupo_204_eComGrupo_200ParaLiderEMembro() throws Exception {
        mockMvc.perform(get("/api/grupos/meu").with(LIDER)).andExpect(status().isNoContent());

        pedirEPegarId();

        mockMvc.perform(get("/api/grupos/meu").with(LIDER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Grupo Alfa"));
        mockMvc.perform(get("/api/grupos/meu").with(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demandaTitulo").value("Sistema de estoque"));
    }

    // ---------- admin ----------

    @Test
    void listar_pendentes_mostraOPedidoParaOAdmin() throws Exception {
        pedirEPegarId();

        mockMvc.perform(get("/api/grupos").param("status", "AGUARDANDO_ADMIN").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].liderNome").value("Lucas Pereira"))
                .andExpect(jsonPath("$[0].demandaTitulo").value("Sistema de estoque"));
    }

    @Test
    void listar_comoAluno_403() throws Exception {
        mockMvc.perform(get("/api/grupos").with(LIDER)).andExpect(status().isForbidden());
    }

    @Test
    void aprovarEConfirmar_atribuiADemandaAoGrupo() throws Exception {
        Long id = pedirEPegarId();

        aprovar(id, 1440)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AGUARDANDO_DEMANDANTE"))
                .andExpect(jsonPath("$.prazoConfirmacao").exists());
        assertEquals(SituacaoDemanda.RESERVADA, situacaoDaDemanda());

        mockMvc.perform(patch("/api/grupos/" + id + "/confirmar").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));
        assertEquals(SituacaoDemanda.ATRIBUIDA, situacaoDaDemanda());
    }

    @Test
    void encerrarDemandaEmAndamento_mantemOsAlunosPresosAoGrupo() throws Exception {
        Long id = pedirEPegarId();
        aprovar(id, 1440).andExpect(status().isOk());
        mockMvc.perform(patch("/api/grupos/" + id + "/confirmar").with(ADMIN)).andExpect(status().isOk());

        Demanda atual = demandaRepository.findById(demanda.getId()).orElseThrow();
        String body = objectMapper.writeValueAsString(DemandaTestData.formularioCompleto(Map.of(
                "titulo", atual.getTitulo(), "descricao", atual.getDescricao(),
                "empresaId", atual.getEmpresa().getId(), "situacao", "ENCERRADA", "versao", atual.getVersao())));
        mockMvc.perform(put("/api/demandas/" + demanda.getId()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ENCERRADA"));
        assertEquals(SituacaoDemanda.ENCERRADA, situacaoDaDemanda());
        assertEquals(StatusGrupo.CONFIRMADO, grupoRepository.findById(id).orElseThrow().getStatus());

        // projeto concluído: alunos continuam presos
        Demanda outra = new Demanda();
        outra.setTitulo("Outra demanda");
        outra.setDescricao("Descrição");
        outra.getCursos().add(CURSO);
        outra.setEmpresa(atual.getEmpresa());
        outra = demandaRepository.save(outra);
        pedir(ANA, outra.getId(), List.of("carla")).andExpect(status().isConflict());
    }

    @Test
    void aprovar_prazoInvalido_400() throws Exception {
        Long id = pedirEPegarId();

        aprovar(id, 0).andExpect(status().isBadRequest());
    }

    @Test
    void aprovar_comoAluno_403() throws Exception {
        Long id = pedirEPegarId();

        mockMvc.perform(patch("/api/grupos/" + id + "/aprovar").with(LIDER)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"prazoMinutos\":60}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void recusar_devolveADemandaEOAlunoPodePedirDeNovo() throws Exception {
        Long id = pedirEPegarId();

        mockMvc.perform(patch("/api/grupos/" + id + "/recusar").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADO_ADMIN"));
        assertEquals(SituacaoDemanda.DISPONIVEL, situacaoDaDemanda());

        pedir(LIDER, demanda.getId(), List.of("ana")).andExpect(status().isCreated());
    }

    @Test
    void prazoVencido_expiraEDemandaVoltaAFicarDisponivel() throws Exception {
        Long id = pedirEPegarId();
        aprovar(id, 60).andExpect(status().isOk());
        Grupo grupo = grupoRepository.findById(id).orElseThrow();
        grupo.setPrazoConfirmacao(Instant.now().minusSeconds(1));
        grupoRepository.save(grupo);

        grupoService.expirarPrazosVencidos();

        assertEquals(StatusGrupo.EXPIRADO, grupoRepository.findById(id).orElseThrow().getStatus());
        assertEquals(SituacaoDemanda.DISPONIVEL, situacaoDaDemanda());
        mockMvc.perform(patch("/api/grupos/" + id + "/confirmar").with(ADMIN)).andExpect(status().isBadRequest());
    }

    @Test
    void excluirDemanda_apagaTambemOsPedidos() throws Exception {
        pedirEPegarId();

        mockMvc.perform(delete("/api/demandas/" + demanda.getId()).with(ADMIN)).andExpect(status().isNoContent());

        assertEquals(0, grupoRepository.count());
    }
}
