package br.com.uniamerica.sgd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Grupo de alunos que pediu uma demanda. Quem pediu é o líder. */
@Entity
@Table(name = "grupo")
@Getter
@Setter
@NoArgsConstructor
public class Grupo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nome;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demanda_id", nullable = false)
    private Demanda demanda;

    @Column(name = "lider_login", nullable = false, length = 100)
    private String liderLogin;

    @Column(name = "lider_nome", nullable = false, length = 150)
    private String liderNome;

    @ElementCollection
    @CollectionTable(name = "grupo_membro", joinColumns = @JoinColumn(name = "grupo_id"))
    private List<MembroGrupo> membros = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusGrupo status = StatusGrupo.AGUARDANDO_ADMIN;

    /** Até quando o demandante pode aceitar (preenchido quando o ADMIN aprova o grupo). */
    @Column(name = "prazo_confirmacao")
    private Instant prazoConfirmacao;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    /** Última decisão sobre o pedido (aprovação, recusa, confirmação ou expiração). */
    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    @Version
    private Long versao;
}
