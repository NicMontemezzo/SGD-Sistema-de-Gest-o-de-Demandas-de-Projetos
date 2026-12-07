package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.AreaAtuacaoRequest;
import br.com.uniamerica.sgd.dto.AreaAtuacaoResponse;
import br.com.uniamerica.sgd.service.AreaAtuacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/areas-atuacao")
@RequiredArgsConstructor
public class AreaAtuacaoController {

    private final AreaAtuacaoService areaAtuacaoService;

    @GetMapping
    public ResponseEntity<List<AreaAtuacaoResponse>> listar() {
        return ResponseEntity.ok(areaAtuacaoService.listar());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AreaAtuacaoResponse> criar(
            @Valid @RequestBody AreaAtuacaoRequest request
    ) {
        AreaAtuacaoResponse criada = areaAtuacaoService.criar(request);
        return ResponseEntity.created(URI.create("/api/areas-atuacao/" + criada.id()))
                .body(criada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AreaAtuacaoResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AreaAtuacaoRequest request
    ) {
        return ResponseEntity.ok(areaAtuacaoService.atualizar(id, request));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        areaAtuacaoService.desativar(id);
        return ResponseEntity.noContent().build();
    }
}