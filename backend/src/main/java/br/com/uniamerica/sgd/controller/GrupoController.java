package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.AlunoResponse;
import br.com.uniamerica.sgd.dto.AprovacaoGrupoRequest;
import br.com.uniamerica.sgd.dto.GrupoRequest;
import br.com.uniamerica.sgd.dto.GrupoResponse;
import br.com.uniamerica.sgd.entity.StatusGrupo;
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

    /** Colegas que o líder pode escolher. */
    @GetMapping("/alunos")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<List<AlunoResponse>> listarAlunos(Authentication auth) {
        return ResponseEntity.ok(grupoService.listarAlunos(auth.getName()));
    }

    /** O aluno escolhe uma demanda e vira líder do grupo. */
    @PostMapping("/grupos")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<GrupoResponse> criar(@Valid @RequestBody GrupoRequest request, Authentication auth) {
        GrupoResponse criado = grupoService.criar(request, auth.getName());
        return ResponseEntity.created(URI.create("/api/grupos/" + criado.id())).body(criado);
    }

    /** Grupo mais recente do aluno logado; 204 se ele ainda não está em nenhum. */
    @GetMapping("/grupos/meu")
    @PreAuthorize("hasRole('ALUNO')")
    public ResponseEntity<GrupoResponse> meu(Authentication auth) {
        return grupoService.buscarDoAluno(auth.getName())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    /** Pedidos dos grupos; ex.: ?status=AGUARDANDO_ADMIN para as notificações. */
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

    /** O demandante aceitou o grupo. */
    @PatchMapping("/grupos/{id}/confirmar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GrupoResponse> confirmar(@PathVariable Long id) {
        return ResponseEntity.ok(grupoService.confirmar(id));
    }

    /** Recusa do ADMIN (antes de aprovar) ou do demandante (depois de aprovar). */
    @PatchMapping("/grupos/{id}/recusar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GrupoResponse> recusar(@PathVariable Long id) {
        return ResponseEntity.ok(grupoService.recusar(id));
    }
}
