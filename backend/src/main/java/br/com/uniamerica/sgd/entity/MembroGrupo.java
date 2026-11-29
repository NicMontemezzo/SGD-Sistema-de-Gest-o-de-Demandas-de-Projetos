package br.com.uniamerica.sgd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Aluno escolhido pelo líder para o grupo (o líder não entra nesta lista). */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MembroGrupo {

    @Column(name = "aluno_login", nullable = false, length = 100)
    private String login;

    @Column(name = "aluno_nome", nullable = false, length = 150)
    private String nome;
}
