-- Cadastro de alunos pela coordenação: liga o login do aluno (API da faculdade) ao curso dele.
-- O aluno só vê as demandas marcadas com o curso dele (demanda_curso).
CREATE TABLE aluno (
    id         BIGSERIAL PRIMARY KEY,
    login      VARCHAR(100) NOT NULL,
    nome       VARCHAR(150) NOT NULL,
    curso      VARCHAR(40)  NOT NULL,
    criado_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    versao     BIGINT       NOT NULL DEFAULT 0
);

-- um cadastro por aluno, sem diferenciar maiúsculas
CREATE UNIQUE INDEX uk_aluno_login ON aluno (LOWER(login));
CREATE INDEX idx_aluno_curso ON aluno (curso);
