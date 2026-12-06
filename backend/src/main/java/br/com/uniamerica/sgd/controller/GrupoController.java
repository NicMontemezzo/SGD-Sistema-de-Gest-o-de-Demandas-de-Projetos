package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.AlunoResponse;
import br.com.uniamerica.sgd.dto.AprovacaoGrupoRequest;
import br.com.uniamerica.sgd.dto.GrupoRequest;
import br.com.uniamerica.sgd.dto.GrupoResponse;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import br.com.uniamerica.sgd.service.EmpresaService;
import br.com.uniamerica.sgd.service.GrupoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GrupoController {

    private final GrupoService grupoService;
    private final EmpresaService empresaService;

    /** Colegas para montar o grupo. */
    @GetMapping("/alunos")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<List<AlunoResponse>> listarAlunos(Authentication auth) {
        return ResponseEntity.ok(grupoService.listarAlunos(auth.getName()));
    }

    /** O aluno pede a demanda e vira líder. */
    @PostMapping("/grupos")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<GrupoResponse> criar(@Valid @RequestBody GrupoRequest request, Authentication auth) {
        GrupoResponse criado = grupoService.criar(request, auth.getName());
        return ResponseEntity.created(URI.create("/api/grupos/" + criado.id())).body(criado);
    }

    /** Grupo do aluno; 204 se não tiver. */
    @GetMapping("/grupos/meu")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<GrupoResponse> meu(Authentication auth) {
        return grupoService.buscarDoAluno(auth.getName())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    /** Pedidos por status (ADMIN). */
    @GetMapping("/grupos")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<GrupoResponse>> listar(@RequestParam(required = false) List<StatusGrupo> status) {
        return ResponseEntity.ok(grupoService.listar(status));
    }

    @PatchMapping("/grupos/{id}/aprovar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GrupoResponse> aprovar(@PathVariable Long id,
                                                 @Valid @RequestBody AprovacaoGrupoRequest request) {
        return ResponseEntity.ok(grupoService.aprovar(id, request.prazoMinutos()));
    }

    /** Pedidos das demandas da empresa logada. */
    @GetMapping("/grupos/empresa")
    @PreAuthorize("hasRole('EMPRESA')")
    public ResponseEntity<List<GrupoResponse>> listarDaEmpresa(Authentication auth) {
        return ResponseEntity.ok(grupoService.listarDaEmpresa(empresaService.idSeForEmpresa(auth)));
    }

    /** Aceite: EMPRESA dona ou ADMIN. */
    @PatchMapping("/grupos/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPRESA')")
    public ResponseEntity<GrupoResponse> confirmar(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(grupoService.confirmar(id, empresaService.idSeForEmpresa(auth)));
    }

    /** Recusa: ADMIN ou EMPRESA dona. */
    @PatchMapping("/grupos/{id}/recusar")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPRESA')")
    public ResponseEntity<GrupoResponse> recusar(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(grupoService.recusar(id, empresaService.idSeForEmpresa(auth)));
    }
}
