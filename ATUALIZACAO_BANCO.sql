USE sistema_livraria;
GO
-- Permite pagamentos com cartão temporário, sem criar cadastro de cartão.
IF COL_LENGTH('dbo.pagamentos_cartao', 'numero_final_temporario') IS NULL
    ALTER TABLE dbo.pagamentos_cartao ADD numero_final_temporario VARCHAR(4) NULL;
GO
ALTER TABLE dbo.pagamentos_cartao ALTER COLUMN cartao_id BIGINT NULL;
GO
