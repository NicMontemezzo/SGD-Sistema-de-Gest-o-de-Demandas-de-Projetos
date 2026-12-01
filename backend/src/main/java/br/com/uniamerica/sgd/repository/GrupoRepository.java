package br.com.uniamerica.sgd.repository;

import br.com.uniamerica.sgd.entity.Grupo;
import br.com.uniamerica.sgd.entity.StatusGrupo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface GrupoRepository extends JpaRepository<Grupo, Long> {

    /** Logins (líderes e membros) dos grupos com estes status. */
    @Query("""
            select g.liderLogin from Grupo g where g.status in :status
            union
            select m.login from Grupo g join g.membros m where g.status in :status
            """)
    List<String> findLoginsEmGrupos(@Param("status") Collection<StatusGrupo> status);

    /** Grupos do aluno, mais recentes primeiro. */
    @EntityGraph(attributePaths = {"demanda", "demanda.empresa"})
    @Query("""
            select distinct g from Grupo g left join g.membros m
            where g.liderLogin = :login or m.login = :login
            order by g.criadoEm desc
            """)
    List<Grupo> findDoAluno(@Param("login") String login);

    @EntityGraph(attributePaths = {"demanda", "demanda.empresa"})
    List<Grupo> findByStatusInOrderByCriadoEmAsc(Collection<StatusGrupo> status);

    /** Pedidos das demandas de uma empresa. */
    @EntityGraph(attributePaths = {"demanda", "demanda.empresa"})
    List<Grupo> findByDemandaEmpresaIdAndStatusInOrderByCriadoEmDesc(Long empresaId, Collection<StatusGrupo> status);

    List<Grupo> findByStatusAndPrazoConfirmacaoBefore(StatusGrupo status, Instant agora);
}
