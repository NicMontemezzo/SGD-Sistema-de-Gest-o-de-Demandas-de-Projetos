-- A expectativa de prazo passa a aceitar um texto maior (até 1500 caracteres).
-- As outras colunas já comportam os novos limites; quem limita é a validação da API.
ALTER TABLE demanda
    ALTER COLUMN expectativa_prazo TYPE VARCHAR(1500);
