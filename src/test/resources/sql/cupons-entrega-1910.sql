SET NOCOUNT ON;
SET XACT_ABORT ON;

-- Massa padrão do Selenium de 19/10: cliente 1, Memórias Póstumas de Brás Cubas (livro 9).
DECLARE @cliente bigint = 1, @livro bigint = 9;
DECLARE @preco decimal(12,2), @estado varchar(20), @total decimal(12,2);

SELECT @preco = preco FROM dbo.livros WHERE id = @livro;
SELECT TOP (1) @estado = estado FROM dbo.enderecos
WHERE cliente_id = @cliente AND salvar_no_cadastro = 1
ORDER BY id;

IF @preco IS NULL OR @estado IS NULL
    THROW 50001, 'Confira o livro e o endereco cadastrado do cliente de teste.', 1;

SET @total = @preco + CASE WHEN UPPER(@estado) = 'SP' THEN 12.00 ELSE 22.00 END;

BEGIN TRANSACTION;

IF NOT EXISTS (
    SELECT 1 FROM dbo.cupons WITH (UPDLOCK, HOLDLOCK)
    WHERE cliente_id = @cliente AND ativo = 1 AND tipo = 'PROMOCIONAL'
      AND codigo LIKE 'SEL-1910-03-%' AND valor = @total - 5.00
)
    INSERT INTO dbo.cupons (codigo, valor, tipo, ativo, cliente_id)
    VALUES ('SEL-1910-03-' + CONVERT(varchar(36), NEWID()), @total - 5.00, 'PROMOCIONAL', 1, @cliente);

IF NOT EXISTS (
    SELECT 1 FROM dbo.cupons WITH (UPDLOCK, HOLDLOCK)
    WHERE cliente_id = @cliente AND ativo = 1 AND tipo = 'TROCA'
      AND codigo LIKE 'SEL-1910-04-%' AND valor = @total + 10.00
)
    INSERT INTO dbo.cupons (codigo, valor, tipo, ativo, cliente_id)
    VALUES ('SEL-1910-04-' + CONVERT(varchar(36), NEWID()), @total + 10.00, 'TROCA', 1, @cliente);

COMMIT TRANSACTION;

SELECT @total AS total_checkout, @total - 5.00 AS cupom_promocional, @total + 10.00 AS cupom_troca;
