package br.com.uniamerica.sgd.dto;

import br.com.uniamerica.sgd.entity.Curso;
import br.com.uniamerica.sgd.entity.ImpactoDemanda;
import br.com.uniamerica.sgd.entity.SituacaoDemanda;
import br.com.uniamerica.sgd.entity.TipoInstituicao;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record DemandaRequest(
        @NotBlank(message = "O título é obrigatório")
        @Size(min = 5, max = 120, message = "O título deve ter entre 5 e 120 caracteres")
        String titulo,

        /** Problema/Demanda. */
        @NotBlank(message = "O problema/demanda é obrigatório")
        @Size(max = 1500, message = "O problema/demanda deve ter no máximo 1500 caracteres")
        String descricao,

        @Size(max = 100, message = "As tecnologias devem ter no máximo 100 caracteres")
        String tecnologias,

        // obrigatório para a coordenação; a EMPRESA não informa (vem do token)
        Long empresaId,

        SituacaoDemanda situacao,

        // obrigatório só na edição (controle de versão / RN-04)
        Long versao,

        @NotNull(message = "O tipo de instituição é obrigatório")
        TipoInstituicao tipoInstituicao,

        @NotBlank(message = "A cidade é obrigatória")
        @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres")
        String cidade,

        @NotBlank(message = "O nome do responsável pela demanda é obrigatório")
        @Size(min = 3, max = 150, message = "O nome do responsável deve ter entre 3 e 150 caracteres")
        String responsavelNome,

        @NotBlank(message = "O e-mail do responsável pela demanda é obrigatório")
        @Email(message = "E-mail do responsável inválido")
        @Size(max = 150, message = "O e-mail do responsável deve ter no máximo 150 caracteres")
        String responsavelEmail,

        // (45) 99999-9999, 45999999999...
        @NotBlank(message = "O WhatsApp do responsável pela demanda é obrigatório")
        @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}$", message = "WhatsApp inválido")
        String responsavelWhatsapp,

        // opcional: um ou mais cursos
        Set<Curso> cursos,

        @NotNull(message = "A quantidade de grupos é obrigatória")
        @Min(value = 1, message = "A quantidade de grupos deve ser de pelo menos 1")
        @Max(value = 50, message = "A quantidade de grupos deve ser de no máximo 50")
        Integer quantidadeGrupos,

        @NotBlank(message = "Os resultados esperados são obrigatórios")
        @Size(max = 1500, message = "Os resultados esperados devem ter no máximo 1500 caracteres")
        String resultadosEsperados,

        @NotNull(message = "O impacto do projeto é obrigatório")
        ImpactoDemanda impacto,

        @NotBlank(message = "A expectativa de prazo é obrigatória")
        @Size(max = 1500, message = "A expectativa de prazo deve ter no máximo 1500 caracteres")
        String expectativaPrazo
) {
}
