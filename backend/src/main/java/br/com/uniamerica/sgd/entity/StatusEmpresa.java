package br.com.uniamerica.sgd.entity;

/**
 * Cadastro da empresa pelo site.
 * <pre>
 * PENDENTE --(coordenação aprova)--> APROVADA --(coordenação desativa)--> DESATIVADA
 *    |                                  ^                                    |
 *    +--(coordenação reprova)--> REPROVADA --+------(coordenação reativa)-----+
 * </pre>
 * Só a APROVADA faz login. Empresas criadas antes do cadastro pelo site já nascem APROVADAS.
 */
public enum StatusEmpresa {
    PENDENTE,
    APROVADA,
    REPROVADA,
    DESATIVADA
}
