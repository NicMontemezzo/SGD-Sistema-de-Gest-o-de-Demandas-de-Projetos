package br.com.uniamerica.sgd.repository;

import br.com.uniamerica.sgd.entity.AreaAtuacao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AreaAtuacaoRepository extends JpaRepository<AreaAtuacao, Long> {
    boolean existsByNomeIgnoreCase(String nome);
    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
