package br.com.uniamerica.sgd.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "empresa")
@Getter
@Setter
@NoArgsConstructor
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, unique = true, length = 18)
    private String cnpj;

    // ---- cadastro pelo site (perfil EMPRESA); vazios nas empresas criadas antes dele ----

    @Column(length = 150)
    private String responsavel;

    /** Login da empresa. */
    @Column(length = 150)
    private String email;

    @Column(length = 20)
    private String telefone;

    /** Senha em BCrypt; nunca vai em resposta da API. */
    @Column(name = "senha_hash", length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusEmpresa status = StatusEmpresa.APROVADA;

    @Column(name = "motivo_status", length = 500)
    private String motivoStatus;

    @Column(name = "cadastrada_em")
    private Instant cadastradaEm;

    @Column(name = "avaliada_por", length = 100)
    private String avaliadaPor;

    @Column(name = "avaliada_em")
    private Instant avaliadaEm;

    // a coluna já existia na V1; evita que duas pessoas da coordenação avaliem a mesma empresa ao mesmo tempo
    @Version
    private Long versao;

    // Lazy e fora do EmpresaResponse: a lista de demandas nunca vai na resposta da API
    @OneToMany(mappedBy = "empresa")
    private List<Demanda> demandas = new ArrayList<>();
}
