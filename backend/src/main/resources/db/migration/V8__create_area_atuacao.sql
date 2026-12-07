CREATE TABLE area_atuacao (
                              id BIGSERIAL PRIMARY KEY,
                              nome VARCHAR(100) NOT NULL,
                              descricao VARCHAR(500),
                              ativo BOOLEAN NOT NULL DEFAULT TRUE,
                              CONSTRAINT uk_area_atuacao_nome UNIQUE (nome)
);