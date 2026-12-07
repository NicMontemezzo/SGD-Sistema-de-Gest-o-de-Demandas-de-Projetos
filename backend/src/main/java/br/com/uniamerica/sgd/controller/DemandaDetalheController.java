package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.DemandaDetalheResponse;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.service.DemandaDetalheService;
import br.com.uniamerica.sgd.service.EmpresaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demandas")
@RequiredArgsConstructor
public class DemandaDetalheController {

    private static final String ROLE_ADMIN = "ROLE_" + Perfil.ADMIN.name();

    private final DemandaDetalheService detalheService;
    private final EmpresaService empresaService;

    /** Qualquer usuário autenticado; o conteúdo muda conforme o perfil. */
    @GetMapping("/{id}/detalhe")
    public ResponseEntity<DemandaDetalheResponse> detalhar(@PathVariable Long id, Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> ROLE_ADMIN.equals(a.getAuthority()));
        Long empresaId = empresaService.idSeForEmpresa(auth);
        return ResponseEntity.ok(detalheService.detalhar(id, admin, empresaId, auth.getName()));
    }
}
