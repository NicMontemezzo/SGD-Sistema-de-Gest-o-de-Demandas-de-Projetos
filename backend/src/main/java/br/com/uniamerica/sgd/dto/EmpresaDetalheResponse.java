package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.StatusEmpresa;

import java.time.Instant;

/** Dados do cadastro para a coordenação avaliar. A senha nunca sai da API. */
public record EmpresaDetalheResponse(
        Long id,
        String nome,
        String cnpj,
        String responsavel,
        String email,
        String telefone,
        StatusEmpresa status,
        String motivoStatus,
        Instant cadastradaEm,
        String avaliadaPor,
        Instant avaliadaEm
) {
    public static EmpresaDetalheResponse from(Empresa e) {
        return new EmpresaDetalheResponse(
                e.getId(), e.getNome(), e.getCnpj(), e.getResponsavel(), e.getEmail(), e.getTelefone(),
                e.getStatus(), e.getMotivoStatus(), e.getCadastradaEm(), e.getAvaliadaPor(), e.getAvaliadaEm());
    }
}
