# Livraria Página Aberta

Projeto acadêmico de comércio eletrônico de livros. A aplicação reúne vitrine, cadastro, carrinho, checkout, gestão de pedidos e trocas, relatório de vendas e atendimento por chatbot. Use somente dados e cartões fictícios.

## Tecnologias verificadas

| Componente | Versão usada |
| --- | --- |
| Windows e Java | Windows 11 x64, Oracle JDK 21.0.10 |
| Maven e build | Maven 3.9.16, Maven Surefire 3.1.2 |
| Backend | Spring Boot 3.2.5, Spring MVC, Spring Data JPA 3.2.5, Hibernate ORM 6.4.4.Final |
| Banco | SQL Server 2022 Express x64, build 16.0.1000.6 |
| Driver JDBC | Microsoft JDBC 12.4.3.jre11 |
| Interface | Thymeleaf 3.1.2.RELEASE, HTML, CSS, JavaScript e Chart.js 4.4.8 |
| Testes | JUnit Jupiter 5.10.2, Selenium 4.14.1, Chrome 158.0.8127.89 na validação |
| Chatbot atual | OpenAI Responses API, modelo `gpt-6-luna` |
| Experimento anterior | Qwen2.5-1.5B-Instruct, LoRA, GGUF Q4 e Ollama. A versão local do Ollama identificada na consolidação foi 0.40.19. |

## Instalação

Instale JDK 21, Maven, SQL Server 2022 com TCP/IP habilitado, a ferramenta `sqlcmd` e Google Chrome. Use Java, SQL Server e biblioteca nativa com arquiteturas compatíveis. O Selenium precisa de um ChromeDriver compatível com o Chrome instalado. O Selenium Manager pode obtê-lo quando houver acesso à rede. O Maven também precisa baixar as dependências na primeira execução. O Chart.js é carregado por CDN.

Execute os comandos em PowerShell, a partir da raiz do projeto.

### SQL Server e JDBC

A configuração padrão em [application.properties](src/main/resources/application.properties) usa `localhost:1433`, banco `sistema_livraria`, conexão criptografada, certificado aceito localmente e autenticação integrada do Windows. Mesmo em uma instância nomeada, configure a porta TCP estática 1433 ou substitua a URL via variável de ambiente. Reinicie o serviço após alterar a configuração de rede.

Para autenticação integrada, conceda à conta Windows que inicia o Java acesso ao banco e disponibilize `mssql-jdbc_auth-12.4.3.x64.dll` da distribuição oficial do driver Microsoft em uma pasta do `PATH` **antes** de iniciar o Java. O artefato Maven do driver não substitui a DLL. Teste a conexão com `sqlcmd`:

```powershell
$servidor = 'localhost,1433'
$banco = 'sistema_livraria'
sqlcmd -S $servidor -d master -E -C -b -Q "SELECT SERVERPROPERTY('ProductVersion') AS versao;"
$jdbcUrl = 'jdbc:sqlserver://localhost:1433;databaseName=sistema_livraria;encrypt=true;trustServerCertificate=true;integratedSecurity=true'
```

`trustServerCertificate=true` e `sqlcmd -C` servem para o servidor local de demonstração. Em outro servidor, configure a validação do certificado. Para usar login SQL, habilite o modo misto, crie uma conta própria com acesso ao banco e configure `SPRING_DATASOURCE_URL` com `integratedSecurity=false`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` no ambiente. Use o prompt oculto da seção da chave para informar a senha ao processo e mantenha credenciais fora dos arquivos versionados. A conta usada para criar ou restaurar o banco precisa das permissões administrativas correspondentes. Para rodar o aplicativo com o esquema já criado e DDL desativado, use uma conta com acesso operacional de leitura e escrita ao banco.

### Opção A — instalar pelo SQL portátil

O [script de instalação](sql/instalacao-sistema_livraria.sql) cria um banco novo. Use somente um nome de banco conhecido e controlado em `Banco`. O script recusa um destino existente.

```powershell
sqlcmd -S $servidor -E -C -b -f 65001 -v "Banco=$banco" -i 'sql/instalacao-sistema_livraria.sql'
```

A carga inclui os 16 títulos, estoque, 219 pedidos e seus relacionamentos. Nomes, CPFs, endereços, cartões, credenciais de cadastro e códigos de cupom foram substituídos por dados demonstrativos. Os dados financeiros, datas, categorias e status das vendas foram preservados. Há preferências fictícias para Maria e Ana. A estrutura de feedback foi mantida e começa sem conversas copiadas da origem.

O script histórico `ATUALIZACAO_BANCO.sql` é para bases antigas. A instalação portátil já inclui a estrutura de pagamento com cartão temporário.

### Opção B — restaurar o backup integral privado

O arquivo `.bak` e seu SHA-256 estão em `entrega-local/` nesta cópia. O backup integral contém a base original, inclusive dados que ficaram fora da instalação portátil. Transfira-o por um canal privado e disponibilize o arquivo em um caminho legível pelo serviço do SQL Server no computador de destino. O backup foi produzido com `COPY_ONLY, CHECKSUM` e passou em `RESTORE VERIFYONLY WITH CHECKSUM`.

No SSMS, use **Databases → Restore Database → Device**, selecione o backup e informe o banco de destino. Na aba **Files**, ajuste os caminhos físicos dos arquivos de dados e log para a instância de destino. Use um banco novo e desmarque a opção de sobrescrever um banco existente. Use SQL Server 2022 ou uma versão mais recente compatível. Crie ou mapeie o login do computador de destino após a restauração. Os nomes lógicos podem ser conferidos com `RESTORE FILELISTONLY FROM DISK = N'<caminho do backup no servidor>'`.

### Chave da OpenAI

Use uma chave de um projeto próprio com acesso ao modelo `gpt-6-luna` e saldo ou faturamento habilitado. Defina a chave no mesmo terminal que inicia o Spring Boot. O prompt abaixo não exibe a chave nem a coloca no texto do comando registrado no histórico.

```powershell
$chaveOpenAI = Read-Host 'Chave OPENAI_API_KEY' -AsSecureString
$env:OPENAI_API_KEY = [System.Net.NetworkCredential]::new('', $chaveOpenAI).Password
$chaveOpenAI.Dispose()
Remove-Variable chaveOpenAI
```

Após encerrar o Spring Boot, use `Remove-Item Env:OPENAI_API_KEY` ou feche o terminal. Configure por terminal se executar duas instâncias. A integração lê a chave somente no servidor. Use um gerenciador de segredos para ambientes compartilhados. O fluxo de vendas pode ser demonstrado sem chave. O atendimento via modelo depende da chave, da rede, da conta, do acesso ao modelo e da disponibilidade do provedor.

### Inicializar o Spring Boot

Para a entrega **19/10** e o gráfico em **8080**, use o modo padrão com aprovação automática após o pagamento.

```powershell
mvn '-Dspring-boot.run.arguments=--spring.jpa.hibernate.ddl-auto=none' spring-boot:run
```

Para a entrega **05/10** em **8081**, use um segundo terminal. O perfil `entrega-0510` mantém compras válidas em `EM PROCESSAMENTO` para a demonstração dessa etapa.

```powershell
mvn '-Dspring-boot.run.profiles=entrega-0510' '-Dspring-boot.run.arguments=--spring.jpa.hibernate.ddl-auto=none' spring-boot:run
```

As instâncias usam o banco configurado para cada processo. Evite executar as suítes de compras em paralelo contra o mesmo banco. Elas criam pedidos e consomem estoque e cupons. Recomenda-se uma base de avaliação derivada da instalação portátil.

## Rotas para avaliação

| Rota | Uso |
| --- | --- |
| `/` | Vitrine, seleção de livros e balão do assistente |
| `/clientes/novo` | Cadastro de cliente |
| `/clientes/consultar?email=<email>` | Consulta do cliente, pedidos e acompanhamento de trocas |
| `/carrinho` | Reserva, endereço, frete, cupons, cartões e finalização |
| `/dashboard` | Painel administrativo, gestão de pedidos e trocas e análise de vendas |
| `/chatbot` | Atendimento, identificação por e-mail de demonstração, preferências e feedback |
| `/api/admin/relatorios/vendas-categoria?inicio=2025-11-10&fim=2026-03-15` | Dados usados pelo gráfico |
| `POST /pedidos/calcular`, `POST /pedidos/finalizar` | Simulação e finalização do checkout |
| `GET /pedidos/listar`, `PUT /pedidos/{id}/status`, `POST /pedidos/{id}/troca` | Consulta, transição e solicitação de troca |
| `GET /cupons/cliente/{id}` | Cupons ativos do cliente |
| `POST /api/chatbot/vitrine`, `POST /api/chatbot/pergunta`, `POST /api/chatbot/feedback/{id}` | Perguntas e avaliação do atendimento |

### Usuários de demonstração na instalação portátil

| Cliente | ID | E-mail |
| --- | ---: | --- |
| Maria Teste Selenium | 1 | `maria.selenium.teste@email.com` |
| Ana Avaliação | 2 | `ana.avaliacao@example.invalid` |

Use o e-mail para identificar o cliente nas telas de demonstração. O histórico ligado a cada ID foi preservado. O checkout usa apenas cartões fictícios. O simulador recusa cartões terminados em `0000`. Os dados de cadastro e e-mails de uma restauração privada seguem o conteúdo original do backup e podem diferir da tabela.

## Testes Selenium e gravação

O [script de 05/10](src/test/resources/sql/cupons-entrega-0510.sql) prepara, se faltarem, um cupom que deixa saldo entre R$ 0,01 e R$ 9,99 e um cupom superior ao total. O [script de 19/10](src/test/resources/sql/cupons-entrega-1910.sql) cria cupons exclusivos dos cenários 03 e 04. Execute apenas a preparação da suíte que vai gravar, imediatamente antes de rodá-la. Os cupons são consumidos durante a execução; execute novamente a preparação antes de repetir a suíte. Os scripts pressupõem o cliente 1, endereço salvo e o livro Memórias Póstumas de Brás Cubas.

### Entrega 05/10 completa

Com a instância de 8081 ativa:

```powershell
sqlcmd -S $servidor -d $banco -E -C -b -f 65001 -i 'src/test/resources/sql/cupons-entrega-0510.sql'
mvn '-DbaseUrl=http://localhost:8081' '-Dtest=Entrega20261005CriacaoPedidoSeleniumTest' test
```

### Entrega 19/10 completa ou somente cenários 03 e 04

Com a instância de 8080 ativa, prepare os cupons e escolha **um** dos comandos Maven. A execução complementar deixa R$ 5,00 para pagamento no cartão no cenário 03 e valida troco de R$ 10,00 no cenário 04.

```powershell
sqlcmd -S $servidor -d $banco -E -C -b -f 65001 -i 'src/test/resources/sql/cupons-entrega-1910.sql'
mvn '-DbaseUrl=http://localhost:8080' '-Dtest=Entrega20261019GerenciarVendasSeleniumTest' '-Dteste.pausaMs=3000' test
```

```powershell
mvn '-DbaseUrl=http://localhost:8080' '-Dtest=Entrega20261019GerenciarVendasSeleniumTest#promocionalMenosDeDez+cupomMaiorQueCompra' '-Dteste.pausaMs=3000' test
```

### Gráfico da entrega final

No dashboard, informe **10/11/2025 a 15/03/2026** e gere o gráfico com todas as categorias selecionadas. A soma esperada é **R$ 10.273,60** em produtos de **63 pedidos entregues**, distribuídos em cinco meses e oito categorias. O Selenium valida os meses, as séries e o total exibido.

```powershell
mvn '-DbaseUrl=http://localhost:8080' '-Dtest=AnaliseVendasSeleniumTest#periodoEntregaFinal' '-Ddemo.pauseMs=3000' test
```

Para rodar a classe inteira, informe também a URL JDBC para os cenários que comparam o gráfico com o banco. Os dois cenários já marcados como desativados permanecerão assim.

```powershell
mvn '-DbaseUrl=http://localhost:8080' "-Ddb.url=$jdbcUrl" '-Dtest=AnaliseVendasSeleniumTest' '-Ddemo.pauseMs=1300' test
```

### Cupom de troca para o novo cadastro da gravação

Cadastre o cliente pela interface antes de executar o [script de gravação](sql/cupom-troca-gravacao.sql). Informe o e-mail exato. O script procura um único cliente ativo, cria um cupom de R$ 60,00 ou reapresenta um cupom de gravação ainda ativo, e retorna o código. A codificação hexadecimal permite passar o e-mail ao SQL sem interpolá-lo como texto executável.

```powershell
$emailGravacao = Read-Host 'E-mail do novo cliente'
$emailHex = [BitConverter]::ToString([Text.Encoding]::Unicode.GetBytes($emailGravacao)).Replace('-', '')
sqlcmd -S $servidor -d $banco -E -C -b -f 65001 -v "EmailHex=$emailHex" -i 'sql/cupom-troca-gravacao.sql'
```

## Chatbot

Os testes simulados não usam a API. Os testes de integração abaixo consultam o SQL Server e simulam a OpenAI. Execute a integração com uma conta Windows que consiga autenticar no banco.

```powershell
mvn '-Dtest=ChatbotServiceTest,OpenAiResponsesTest' test
mvn '-Dtest=ChatbotSqlServerIT#carregaTelasEConsultasDeRegressaoSemEscritas+vitrineAnonimaUsaOEstoqueDoSqlServerEExibeFalhaDoProvedor' test
```

O contrato opcional usa uma chamada real e requer a chave configurada no terminal.

```powershell
mvn '-Dtest=OpenAiResponsesTest#contratoRealComUmaPerguntaSintetica' '-Dchatbot.teste-openai-real=true' test
```

O projeto começou com Qwen2.5-1.5B-Instruct ajustado por LoRA. A versão v2 documentou 14 exemplos, três épocas e 42 passos, com feedback revisado. O Ollama servia localmente o GGUF Q4. Essa arquitetura permitia testes offline, mas a filtragem textual e as respostas livres podiam recomendar obras pouco pertinentes e não validavam estoque ou títulos antes de exibir a resposta.

Na migração para OpenAI, o modelo passou a interpretar a intenção e selecionar IDs em JSON. O Java valida os IDs, consulta o SQL Server e monta a resposta com dados do catálogo. Recomendações abertas usam compras, preferências declaradas e feedback; compras antigas influenciam a prioridade sem excluir automaticamente títulos. A aplicação usa inferência, sem treinamento na API. Os adaptadores, o GGUF, os Modelfiles e os conjuntos de dados do experimento anterior foram mantidos localmente. O [relatório da migração](RELATORIO_CHATBOT_OPENAI.md) descreve o histórico da implementação.

## Resultados e evidências

| Execução arquivada | Resultado |
| --- | --- |
| 05/10, suíte completa | 8 aprovados, 0 falhas, 0 erros, 0 ignorados |
| 19/10, suíte completa original | 9 aprovados, 0 falhas, 0 erros, 2 ignorados por falta de cupons adequados |
| 19/10, complemento dos cenários 03 e 04 | 2 aprovados, 0 falhas, 0 erros, 0 ignorados. Os outros nove não foram reexecutados no complemento. |
| Gráfico, período solicitado | 1 aprovado, 0 falhas, 0 erros, 0 ignorados |
| Chatbot, regressão final arquivada | 28 testes simulados e 2 de leitura no SQL Server aprovados. O contrato real opcional ficou desativado nessa execução. |
| Instalação do SQL portátil | Carga validada em banco separado, com as 14 chaves estrangeiras ativas. Vitrine, dashboard e chatbot responderam HTTP 200 no Spring Boot, e a API do gráfico retornou R$ 10.273,60. |

Os relatórios públicos em [evidências](evidencias/README.md) preservam resultados por método e motivos dos skips. Os originais ficam em `entrega-local/evidencias-originais/`. As validações manuais relatadas com a API real confirmaram programação, Java, desenvolvimento de software, ausência de livros sobre COBOL, recusa de perguntas absurdas e descrição de O Hobbit. Esses relatos são separados dos resultados automatizados.

## Limitações e entrega

- A aplicação e a autenticação simplificada por e-mail foram preparadas para avaliação local. As rotas administrativas ainda não exigem um perfil de administrador. O cenário de bloqueio administrativo da análise de vendas está desativado.
- O cenário antigo que muda um pedido para entregue durante a análise do gráfico também está desativado. A validação do período fixo não modifica pedidos.
- O pagamento é um simulador acadêmico e os cartões devem ser inventados. Use somente a carga fictícia em demonstrações públicas.
- A instalação portátil preserva as vendas e os relacionamentos relevantes, mas não replica conversas, credenciais, dados pessoais, objetos auxiliares de teste nem logins da instância. Esses elementos do banco original ficam no backup privado, quando presentes.
- A pasta `entrega-local/`, o `target/`, os perfis do navegador e o treinamento anterior ficam fora do Git. Confira novamente o conteúdo staged na cópia que tiver repositório Git. Ao transferir a entrega, compartilhe o SQL portátil publicamente e trate o backup integral como arquivo privado.
