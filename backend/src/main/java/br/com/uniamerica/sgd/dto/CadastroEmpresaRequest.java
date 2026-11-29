package br.com.uniamerica.sgd.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.br.CNPJ;

/** Cadastro público da empresa. Fica PENDENTE até a coordenação aprovar. */
public record CadastroEmpresaRequest(
        @NotBlank(message = "O nome da empresa é obrigatório")
        @Size(min = 3, max = 150, message = "O nome da empresa deve ter entre 3 e 150 caracteres")
        String nome,

        // confere os dígitos verificadores; aceita com ou sem pontuação
        @NotBlank(message = "O CNPJ é obrigatório")
        @CNPJ(message = "CNPJ inválido")
        String cnpj,

        @NotBlank(message = "O nome do responsável é obrigatório")
        @Size(min = 3, max = 150, message = "O nome do responsável deve ter entre 3 e 150 caracteres")
        String responsavel,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres")
        String email,

        // (45) 99999-9999, 45 3333-4444, 45999999999...
        @NotBlank(message = "O telefone é obrigatório")
        @Pattern(regexp = "^\\(?\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}$", message = "Telefone inválido")
        String telefone,

        // BCrypt só usa os primeiros 72 bytes
        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String senha
) {
}
