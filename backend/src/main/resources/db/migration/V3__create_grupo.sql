-- Grupos de alunos que pedem uma demanda (o aluno que pede é o líder)
CREATE TABLE grupo (
    id                 BIGSERIAL PRIMARY KEY,
    nome               VARCHAR(80)  NOT NULL,
    demanda_id         BIGINT       NOT NULL,
    lider_login        VARCHAR(100) NOT NULL,
    lider_nome         VARCHAR(150) NOT NULL,
    status             VARCHAR(30)  NOT NULL DEFAULT 'AGUARDANDO_ADMIN',
    prazo_confirmacao  TIMESTAMP WITH TIME ZONE,
    criado_em          TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em      TIMESTAMP WITH TIME ZONE,
    versao             BIGINT       NOT NULL DEFAULT 0,
    -- excluir a demanda apaga também os pedidos dos grupos por ela
    CONSTRAINT fk_grupo_demanda FOREIGN KEY (demanda_id) REFERENCES demanda (id) ON DELETE CASCADE
);

CREATE INDEX idx_grupo_demanda ON grupo (demanda_id);
CREATE INDEX idx_grupo_status ON grupo (status);

-- Alunos escolhidos pelo líder (o líder fica só em grupo.lider_login)
CREATE TABLE grupo_membro (
    grupo_id     BIGINT       NOT NULL,
    aluno_login  VARCHAR(100) NOT NULL,
    aluno_nome   VARCHAR(150) NOT NULL,
    CONSTRAINT fk_grupo_membro_grupo FOREIGN KEY (grupo_id) REFERENCES grupo (id) ON DELETE CASCADE,
    CONSTRAINT uk_grupo_membro UNIQUE (grupo_id, aluno_login)
);
