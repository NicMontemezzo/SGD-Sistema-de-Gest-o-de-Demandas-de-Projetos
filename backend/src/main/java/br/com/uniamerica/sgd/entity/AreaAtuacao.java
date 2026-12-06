package br.com.uniamerica.sgd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "area_atuacao")
@Getter
@Setter
@NoArgsConstructor
public class AreaAtuacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String nome;
    @Column(length = 500)
    private String descricao;

    @Column(nullable = false)
    private Boolean ativo = true;

}
