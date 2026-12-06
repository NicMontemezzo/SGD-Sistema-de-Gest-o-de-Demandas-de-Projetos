package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.DemandaRequest;
import br.com.uniamerica.sgd.dto.DemandaResponse;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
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

    /** EMPRESA: o filtro de empresa vem do token. */
    @GetMapping
    public ResponseEntity<Page<DemandaResponse>> listar(
            @RequestParam(required = false) String titulo,
            @RequestParam(required = false) SituacaoDemanda situacao,
            @RequestParam(required = false) Long empresaId,
            @PageableDefault(size = 10, sort = "titulo") Pageable pageable,
            Authentication auth) {
        Long daEmpresaLogada = empresaService.idSeForEmpresa(auth);
        Long filtroEmpresa = daEmpresaLogada != null ? daEmpresaLogada : empresaId;
        return ResponseEntity.ok(demandaService.listar(titulo, situacao, filtroEmpresa, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DemandaResponse> buscarPorId(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(demandaService.buscarPorId(id, empresaService.idSeForEmpresa(auth)));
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
