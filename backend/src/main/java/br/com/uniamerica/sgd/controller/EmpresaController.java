package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.CadastroEmpresaRequest;
import br.com.uniamerica.sgd.dto.EmpresaDetalheResponse;
import br.com.uniamerica.sgd.dto.EmpresaResponse;
import br.com.uniamerica.sgd.dto.MotivoRequest;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import br.com.uniamerica.sgd.service.EmpresaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/empresas")
@RequiredArgsConstructor
public class EmpresaController {

    private final EmpresaService empresaService;

    /** Empresas aprovadas (formulário e filtro de demandas). */
    @GetMapping
    public ResponseEntity<List<EmpresaResponse>> listar() {
        return ResponseEntity.ok(empresaService.listar());
    }

    /** Cadastro público da empresa; fica PENDENTE até a coordenação aprovar. */
    @PostMapping("/cadastro")
    public ResponseEntity<EmpresaDetalheResponse> cadastrar(@Valid @RequestBody CadastroEmpresaRequest request) {
        EmpresaDetalheResponse criada = empresaService.cadastrar(request);
        return ResponseEntity.created(URI.create("/api/empresas/" + criada.id())).body(criada);
    }

    /** Cadastros para a coordenação avaliar; ex.: ?status=PENDENTE. */
    @GetMapping("/cadastros")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<EmpresaDetalheResponse>> listarCadastros(
            @RequestParam(required = false) List<StatusEmpresa> status) {
        return ResponseEntity.ok(empresaService.listarCadastros(status));
    }

    /** Aprova o cadastro ou reativa a empresa. */
    @PatchMapping("/{id}/aprovar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmpresaDetalheResponse> aprovar(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(empresaService.aprovar(id, auth.getName()));
    }

    @PatchMapping("/{id}/reprovar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmpresaDetalheResponse> reprovar(@PathVariable Long id,
                                                           @Valid @RequestBody MotivoRequest request,
                                                           Authentication auth) {
        return ResponseEntity.ok(empresaService.reprovar(id, request.motivo(), auth.getName()));
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmpresaDetalheResponse> desativar(@PathVariable Long id,
                                                            @Valid @RequestBody MotivoRequest request,
                                                            Authentication auth) {
        return ResponseEntity.ok(empresaService.desativar(id, request.motivo(), auth.getName()));
    }
}
