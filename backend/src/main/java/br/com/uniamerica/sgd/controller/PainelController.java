package br.com.uniamerica.sgd.controller;

import br.com.uniamerica.sgd.dto.PainelResponse;
import br.com.uniamerica.sgd.entity.Perfil;
import br.com.uniamerica.sgd.service.EmpresaService;
import br.com.uniamerica.sgd.service.PainelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/painel")
@RequiredArgsConstructor
public class PainelController {

    private static final String ROLE_ADMIN = "ROLE_" + Perfil.ADMIN.name();

    private final PainelService painelService;
    private final EmpresaService empresaService;

    /** Qualquer usuário autenticado; o conteúdo muda conforme o perfil. */
    @GetMapping
    public ResponseEntity<PainelResponse> resumo(Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> ROLE_ADMIN.equals(a.getAuthority()));
        Long empresaId = empresaService.idSeForEmpresa(auth);
        return ResponseEntity.ok(painelService.resumo(admin, empresaId));
    }
}
