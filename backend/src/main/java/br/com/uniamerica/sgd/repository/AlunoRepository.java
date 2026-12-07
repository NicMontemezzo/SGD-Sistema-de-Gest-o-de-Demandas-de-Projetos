package br.com.uniamerica.sgd.repository;

import br.com.uniamerica.sgd.entity.Aluno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface AlunoRepository extends JpaRepository<Aluno, Long>, JpaSpecificationExecutor<Aluno> {

    Optional<Aluno> findByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCase(String login);
}
