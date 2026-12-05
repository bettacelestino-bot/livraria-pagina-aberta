:ON ERROR EXIT
SET NOCOUNT ON;
SET XACT_ABORT ON;

-- Cliente 1 e a primeira opção de endereço cadastrado do checkout.
DECLARE @cliente bigint = 1, @preco decimal(12,2), @estado varchar(20), @total decimal(12,2);
SELECT TOP (1) @preco = preco FROM dbo.livros
WHERE titulo COLLATE Latin1_General_CI_AI = 'Memorias Postumas de Bras Cubas'
ORDER BY id;
SELECT TOP (1) @estado = estado FROM dbo.enderecos
WHERE cliente_id = @cliente AND salvar_no_cadastro = 1 ORDER BY id;

IF @preco IS NULL OR @estado IS NULL
    THROW 50001, 'Confira o livro e o endereco cadastrado do cliente de teste.', 1;

SET @total = @preco + CASE WHEN UPPER(@estado) = 'SP' THEN 12.00 ELSE 22.00 END;
BEGIN TRANSACTION;

IF NOT EXISTS (
    SELECT 1 FROM dbo.cupons WITH (UPDLOCK, HOLDLOCK)
    WHERE cliente_id = @cliente AND ativo = 1 AND valor > @total - 10 AND valor < @total
)
    INSERT INTO dbo.cupons (codigo, valor, tipo, ativo, cliente_id)
    VALUES ('SEL-0510-05-' + CONVERT(varchar(36), NEWID()), @total - 5.00, 'PROMOCIONAL', 1, @cliente);

IF NOT EXISTS (
    SELECT 1 FROM dbo.cupons WITH (UPDLOCK, HOLDLOCK)
    WHERE cliente_id = @cliente AND ativo = 1 AND valor > @total
)
    INSERT INTO dbo.cupons (codigo, valor, tipo, ativo, cliente_id)
    VALUES ('SEL-0510-06-' + CONVERT(varchar(36), NEWID()), @total + 10.00, 'TROCA', 1, @cliente);

COMMIT TRANSACTION;
SELECT @total AS total_checkout;
