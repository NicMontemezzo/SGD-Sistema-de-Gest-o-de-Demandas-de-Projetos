package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.Demanda;
import br.com.uniamerica.sgd.entity.ImpactoDemanda;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.TipoInstituicao;

import java.util.List;

public record DemandaResponse(
        Long id,
        String titulo,
        String descricao,
        String tecnologias,
        Long empresaId,
        String empresaNome,
        SituacaoDemanda situacao,
        Long versao,
        TipoInstituicao tipoInstituicao,
        String cidade,
        String responsavelNome,
        String responsavelEmail,
        String responsavelWhatsapp,
        List<Curso> cursos,
        Integer quantidadeGrupos,
        String resultadosEsperados,
        ImpactoDemanda impacto,
        String expectativaPrazo,
        boolean criadaPelaEmpresa
) {
    public static DemandaResponse from(Demanda d) {
        return new DemandaResponse(
                d.getId(), d.getTitulo(), d.getDescricao(), d.getTecnologias(),
                d.getEmpresa().getId(), d.getEmpresa().getNome(),
                d.getSituacao(), d.getVersao(),
                d.getTipoInstituicao(), d.getCidade(),
                d.getResponsavelNome(), d.getResponsavelEmail(), d.getResponsavelWhatsapp(),
                // na ordem da lista de cursos
                d.getCursos().stream().sorted().toList(),
                d.getQuantidadeGrupos(), d.getResultadosEsperados(), d.getImpacto(), d.getExpectativaPrazo(),
                d.isCriadaPelaEmpresa());
    }
}
