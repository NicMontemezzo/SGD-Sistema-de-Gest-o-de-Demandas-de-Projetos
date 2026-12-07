package br.com.uniamerica.sgd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "demanda")
@Getter
@Setter
@NoArgsConstructor
public class Demanda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titulo;

    /** Problema/Demanda. */
    @Column(nullable = false, length = 4000)
    private String descricao;

    @Column(length = 500)
    private String tecnologias;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoDemanda situacao = SituacaoDemanda.DISPONIVEL;

    // formulário completo (V5); nulos só nas demandas antigas

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_instituicao", length = 30)
    private TipoInstituicao tipoInstituicao;

    @Column(length = 100)
    private String cidade;

    @Column(name = "responsavel_nome", length = 150)
    private String responsavelNome;

    @Column(name = "responsavel_email", length = 150)
    private String responsavelEmail;

    @Column(name = "responsavel_whatsapp", length = 20)
    private String responsavelWhatsapp;

    /** Opcional: cursos de graduação que poderiam ajudar. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "demanda_curso", joinColumns = @JoinColumn(name = "demanda_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "curso", nullable = false, length = 40)
    private Set<Curso> cursos = new HashSet<>();

    /** Até quantos grupos (de 3 a 4 alunos) podem atender esta demanda. */
    @Column(name = "quantidade_grupos")
    private Integer quantidadeGrupos;

    @Column(name = "resultados_esperados", length = 4000)
    private String resultadosEsperados;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private ImpactoDemanda impacto;

    @Column(name = "expectativa_prazo", length = 1500)
    private String expectativaPrazo;

    /** TRUE quando a própria empresa cadastrou; FALSE quando foi a coordenação. */
    @Column(name = "criada_pela_empresa", nullable = false)
    private boolean criadaPelaEmpresa;

    @Version
    private Long versao;
}
