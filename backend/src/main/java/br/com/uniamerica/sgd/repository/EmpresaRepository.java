package br.com.uniamerica.sgd.repository;

import br.com.uniamerica.sgd.entity.Empresa;
import br.com.uniamerica.sgd.entity.StatusEmpresa;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    /** Empresas que aparecem no formulário de demanda: só as aprovadas. */
    List<Empresa> findAllByStatusOrderByNomeAsc(StatusEmpresa status);

    /** Cadastros para a coordenação avaliar. */
    List<Empresa> findByStatusIn(Collection<StatusEmpresa> status, Sort sort);

    Optional<Empresa> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByCnpj(String cnpj);
}
