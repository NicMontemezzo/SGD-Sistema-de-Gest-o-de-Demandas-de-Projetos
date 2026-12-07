package br.com.uniamerica.sgd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Aluno da faculdade ligado ao curso (define quais demandas ele vê). */
@Entity
@Table(name = "aluno")
@Getter
@Setter
@NoArgsConstructor
public class Aluno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Login na API da faculdade. */
    @Column(nullable = false, length = 100)
    private String login;

    @Column(nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Curso curso;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Version
    private Long versao;
}
