-- Formulário completo da demanda (preenchido pela coordenação ou pela própria empresa).
-- As colunas novas aceitam nulo só por causa das demandas que já existem; a API exige os campos
-- obrigatórios ao criar e ao editar.
ALTER TABLE demanda
    ALTER COLUMN descricao TYPE VARCHAR(4000),
    ADD COLUMN tipo_instituicao      VARCHAR(30),
    ADD COLUMN cidade                VARCHAR(100),
    ADD COLUMN responsavel_nome      VARCHAR(150),
    ADD COLUMN responsavel_email     VARCHAR(150),
    ADD COLUMN responsavel_whatsapp  VARCHAR(20),
    ADD COLUMN quantidade_grupos     INTEGER,
    ADD COLUMN resultados_esperados  VARCHAR(4000),
    ADD COLUMN impacto               VARCHAR(10),
    ADD COLUMN expectativa_prazo     VARCHAR(200),
    -- TRUE quando a própria empresa cadastrou a demanda; FALSE quando foi a coordenação
    ADD COLUMN criada_pela_empresa   BOOLEAN NOT NULL DEFAULT FALSE;

-- cursos de graduação que poderiam ajudar (opcional, um ou mais)
CREATE TABLE demanda_curso (
    demanda_id  BIGINT      NOT NULL,
    curso       VARCHAR(40) NOT NULL,
    CONSTRAINT fk_demanda_curso_demanda FOREIGN KEY (demanda_id) REFERENCES demanda (id) ON DELETE CASCADE,
    CONSTRAINT uk_demanda_curso UNIQUE (demanda_id, curso)
);
