package br.com.uniamerica.sgd.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Prazo que o demandante tem para aceitar o grupo: 24 h = 1440, 48 h = 2880 ou um valor personalizado. */
public record AprovacaoGrupoRequest(
        @NotNull(message = "O prazo é obrigatório")
        @Min(value = 1, message = "O prazo deve ser de pelo menos 1 minuto")
        @Max(value = 43200, message = "O prazo deve ser de no máximo 30 dias")
        Integer prazoMinutos
) {
}
