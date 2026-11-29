-- Perfil EMPRESA: a própria empresa se cadastra pelo site e só entra depois que a coordenação aprova.
-- As empresas que já existem (V2 e as criadas antes) continuam APROVADAS, mas sem login (sem e-mail e senha).
ALTER TABLE empresa
    ADD COLUMN responsavel    VARCHAR(150),
    ADD COLUMN email          VARCHAR(150),
    ADD COLUMN telefone       VARCHAR(20),
    ADD COLUMN senha_hash     VARCHAR(100),
    ADD COLUMN status         VARCHAR(20) NOT NULL DEFAULT 'APROVADA',
    -- motivo da reprovação (a empresa vê) ou da desativação (só a coordenação vê)
    ADD COLUMN motivo_status  VARCHAR(500),
    ADD COLUMN cadastrada_em  TIMESTAMP WITH TIME ZONE,
    -- auditoria mínima: quem da coordenação avaliou por último e quando
    ADD COLUMN avaliada_por   VARCHAR(100),
    ADD COLUMN avaliada_em    TIMESTAMP WITH TIME ZONE;

-- o e-mail é o login da empresa: único, sem diferenciar maiúsculas
CREATE UNIQUE INDEX uk_empresa_email ON empresa (LOWER(email));
CREATE INDEX idx_empresa_status ON empresa (status);
