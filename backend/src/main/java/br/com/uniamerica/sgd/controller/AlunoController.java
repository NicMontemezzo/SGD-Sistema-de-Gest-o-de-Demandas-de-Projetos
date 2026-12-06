package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.AlunoCadastroRequest;
import br.com.uniamerica.sgd.dto.AlunoCadastroResponse;
import br.com.uniamerica.sgd.dto.AlunoFaculdadeResponse;
import br.com.uniamerica.sgd.dto.MeuCursoResponse;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.service.AlunoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * CRUD de alunos (só a coordenação). Fica em /api/alunos/cadastros porque
 * GET /api/alunos já é a lista de colegas usada pelo aluno ao montar o grupo.
 */
@RestController
@RequestMapping("/api/alunos")
@RequiredArgsConstructor
public class AlunoController {

    private final AlunoService alunoService;

    @GetMapping("/cadastros")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AlunoCadastroResponse>> listar(@RequestParam(required = false) String busca,
                                                              @RequestParam(required = false) Curso curso) {
        return ResponseEntity.ok(alunoService.listar(busca, curso));
    }

    @GetMapping("/cadastros/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AlunoCadastroResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(alunoService.buscarPorId(id));
    }

    @PostMapping("/cadastros")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AlunoCadastroResponse> criar(@Valid @RequestBody AlunoCadastroRequest request) {
        AlunoCadastroResponse criado = alunoService.criar(request);
        return ResponseEntity.created(URI.create("/api/alunos/cadastros/" + criado.id())).body(criado);
    }

    @PutMapping("/cadastros/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AlunoCadastroResponse> atualizar(@PathVariable Long id,
                                                           @Valid @RequestBody AlunoCadastroRequest request) {
        return ResponseEntity.ok(alunoService.atualizar(id, request));
    }

    @DeleteMapping("/cadastros/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        alunoService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    /** Alunos da API da faculdade, para escolher no formulário. */
    @GetMapping("/faculdade")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AlunoFaculdadeResponse>> listarDaFaculdade() {
        return ResponseEntity.ok(alunoService.listarDaFaculdade());
    }

    /** Curso do aluno logado (curso null: ainda sem cadastro). */
    @GetMapping("/meu-curso")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<MeuCursoResponse> meuCurso(Authentication auth) {
        return ResponseEntity.ok(new MeuCursoResponse(alunoService.cursoDoAluno(auth.getName()).orElse(null)));
    }
}
