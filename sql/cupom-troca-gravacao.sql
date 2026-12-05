:ON ERROR EXIT
SET NOCOUNT ON;
SET XACT_ABORT ON;

-- EmailHex é o e-mail em UTF-16LE hexadecimal, sem prefixo 0x.
DECLARE @email nvarchar(100) = LTRIM(RTRIM(CONVERT(nvarchar(100), TRY_CONVERT(varbinary(200), '$(EmailHex)', 2))));
DECLARE @cliente bigint, @quantidade int;

IF NULLIF(@email, '') IS NULL
    THROW 50001, 'Informe o e-mail do cliente cadastrado durante a gravacao.', 1;

BEGIN TRANSACTION;
SELECT @cliente = MIN(id), @quantidade = COUNT(*)
FROM dbo.clientes
WHERE email = @email AND ativo = 1;

IF @quantidade <> 1
    THROW 50002, 'O e-mail deve identificar exatamente um cliente ativo.', 1;

DECLARE @codigo varchar(50);
SELECT TOP (1) @codigo = codigo
FROM dbo.cupons WITH (UPDLOCK, HOLDLOCK)
WHERE cliente_id = @cliente AND ativo = 1 AND tipo = 'TROCA'
  AND codigo LIKE 'GRAVACAO-TROCA-%'
ORDER BY id;

IF @codigo IS NULL
BEGIN
    SET @codigo = 'GRAVACAO-TROCA-' + REPLACE(CONVERT(varchar(36), NEWID()), '-', '');
    INSERT INTO dbo.cupons (codigo, valor, tipo, ativo, cliente_id)
    VALUES (@codigo, 60.00, 'TROCA', 1, @cliente);
END;

COMMIT TRANSACTION;
SELECT @cliente AS cliente_id, codigo, valor, tipo FROM dbo.cupons WHERE codigo = @codigo;
