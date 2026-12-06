package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.DemandaRequest;
import br.com.uniamerica.sgd.dto.DemandaResponse;
import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.service.AlunoService;
import br.com.uniamerica.sgd.service.DemandaService;
import br.com.uniamerica.sgd.service.EmpresaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/demandas")
@RequiredArgsConstructor
public class DemandaController {

    private final DemandaService demandaService;
    private final EmpresaService empresaService;
    private final AlunoService alunoService;

    /** EMPRESA: o filtro de empresa vem do token. ALUNO: só as demandas do curso dele. */
    @GetMapping
    public ResponseEntity<Page<DemandaResponse>> listar(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) SituacaoDemanda situacao,
            @RequestParam(required = false) Long empresaId,
            @PageableDefault(size = 10, sort = "titulo") Pageable pageable,
            Authentication auth) {
        Long daEmpresaLogada = empresaService.idSeForEmpresa(auth);
        Long filtroEmpresa = daEmpresaLogada != null ? daEmpresaLogada : empresaId;
        if (!alunoService.ehAluno(auth)) {
            return ResponseEntity.ok(demandaService.listar(titulo, situacao, filtroEmpresa, pageable));
        }
        // aluno sem curso cadastrado pela coordenação não vê nenhuma demanda
        Curso curso = alunoService.cursoDoAluno(auth.getName()).orElse(null);
        return ResponseEntity.ok(demandaService.listarDoCurso(titulo, situacao, filtroEmpresa, curso, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DemandaResponse> buscarPorId(@PathVariable Long id, Authentication auth) {
        Long daEmpresa = empresaService.idSeForEmpresa(auth);
        if (!alunoService.ehAluno(auth)) {
            return ResponseEntity.ok(demandaService.buscarPorId(id, daEmpresa));
        }
        // demanda de outro curso (ou aluno sem curso) dá 404
        Curso curso = alunoService.cursoDoAluno(auth.getName())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Demanda não encontrada: " + id));
        return ResponseEntity.ok(demandaService.buscarPorId(id, daEmpresa, curso));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        demandaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * A coordenação cadastra para qualquer empresa aprovada; a EMPRESA cadastra só para ela mesma
     * (a empresa vem do token e precisa estar aprovada).
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPRESA')")
    public ResponseEntity<DemandaResponse> criar(@Valid @RequestBody DemandaRequest request, Authentication auth) {
        DemandaResponse criada = demandaService.criar(request, empresaService.idSeForEmpresa(auth));
        return ResponseEntity.created(URI.create("/api/demandas/" + criada.id())).body(criada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DemandaResponse> atualizar(@PathVariable Long id,
                                                     @Valid @RequestBody DemandaRequest request) {
        return ResponseEntity.ok(demandaService.atualizar(id, request));
    }
}
