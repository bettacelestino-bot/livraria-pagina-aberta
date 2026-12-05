# Migração do chatbot da Livraria Página Aberta para a OpenAI

O assistente da página de atendimento e o balão da vitrine consultam o catálogo da livraria pelo Spring Boot. O modelo GPT-6 Luna interpreta a pergunta e, quando há candidatos adequados, seleciona IDs de livros. O Java confirma os dados e a disponibilidade no SQL Server antes de mostrar recomendações.

## Diagnóstico da integração anterior

O `ChatbotService` classificava a pergunta por expressões exatas. Quando nenhuma regra correspondia, usava `RECOMENDACAO`, inclusive para perguntas fora do contexto. Os candidatos eram os primeiros 30 livros disponíveis ordenados por correspondências textuais, preferências e compras. A seleção podia incluir livros cuja pontuação de relevância para a pergunta era zero. Assim, quando o texto da pergunta não tinha correspondência, as afinidades antigas ou a ordem dos registros podiam manter o mesmo livro saliente no prompt. O Ollama devolvia texto livre e o sistema persistia e exibia esse texto sem conferir o título, o estoque ou a pertinência. A combinação explica como a mesma obra podia aparecer em assuntos diferentes. A influência exata do treinamento antigo sobre uma resposta específica não foi medida.

Uma consulta agregada à base local encontrou 31 interações anteriores. Em 16, o campo de resposta continha o nome do *Dicionário de Epidemiologia*. Havia quatro avaliações positivas e cinco negativas. Esses números medem menções no texto, sem distinguir recomendações, explicações ou citações. Também não vinculam as 16 menções às três perguntas específicas desta entrega.

As preferências eram salvas em `chatbot_preferencias` e enviadas integralmente no prompt. O histórico vinha de pedidos aprovados, em transporte ou entregues. O serviço enviava títulos comprados e contagens por categoria e excluía títulos já adquiridos das recomendações. O feedback era o campo booleano `util` de `chatbot_interacoes` e não participava das recomendações em execução. O script `atualizar_dataset.py` exportava os registros para um fluxo offline de revisão. O balão da vitrine tinha um fluxo independente, filtrando títulos e categorias de `localStorage` por substring.

## Arquivos da entrega

| Arquivo | Alteração |
| --- | --- |
| `pom.xml` | Alinha o alvo de compilação ao Java 21 usado no ambiente. |
| `src/main/resources/application.properties` | Remove a propriedade do modelo local. |
| `src/main/java/com/livraria/sistema/service/ChatbotService.java` | Interpreta a intenção, consulta e ranqueia candidatos, valida recomendações e persiste interações identificadas. |
| `src/main/java/com/livraria/sistema/service/OpenAiResponses.java` | Novo cliente HTTP da Responses API e tratamento de falhas. |
| `src/main/java/com/livraria/sistema/service/SinopsesChatbot.java` | Novas sinopses curtas verificadas e associadas a título e autor. |
| `src/main/java/com/livraria/sistema/controller/ChatbotController.java` | Adiciona a entrada da vitrine e mensagens HTTP de erro para o frontend. |
| `src/main/java/com/livraria/sistema/repository/EstoqueRepository.java` | Consultas de leitura para candidatos em estoque e reconfirmação de disponibilidade. |
| `src/main/java/com/livraria/sistema/repository/ChatbotInteracaoRepository.java` | Consulta feedbacks recentes do cliente. |
| `src/main/resources/templates/index.html` | Limita a pergunta do balão e usa o evento de teclado correspondente. |
| `src/main/resources/static/js/chatbot.js` | Exibe as mensagens devolvidas pelo servidor e envia JSON em UTF-8. |
| `src/main/resources/static/js/script.js` | Substitui a busca local do balão por uma chamada ao Spring e renderiza a resposta como texto. |
| `src/test/java/com/livraria/sistema/service/ChatbotServiceTest.java` | Cenários do atendimento, personalização, estoque e feedback com dependências simuladas. |
| `src/test/java/com/livraria/sistema/service/OpenAiResponsesTest.java` | Contrato HTTP simulado, falhas e teste real opcional de uma chamada. |
| `src/test/java/com/livraria/sistema/service/ChatbotSqlServerIT.java` | Integração HTTP, persistência com rollback e consultas de regressão. |
| `RELATORIO_CHATBOT_OPENAI.md` | Relatório técnico e instruções de execução. |

O código reutiliza `Livro`, `Estoque`, `Pedido`, `ItemPedido`, `PreferenciaCliente`, `ChatbotInteracao` e os repositories existentes. A migração dispensa alterações no esquema. A pasta original, os adaptadores LoRA, os arquivos GGUF, os Modelfiles, os datasets, os scripts e os registros de treinamento foram preservados.

## Classes, métodos e parâmetros

| Classe | Método e parâmetros | Responsabilidade |
| --- | --- | --- |
| `ChatbotController` | `tela()`, `login(Login, HttpSession)`, `sair(HttpSession)` | Carrega a página, identifica o cliente por e-mail cadastrado e encerra a sessão do chat. |
| `ChatbotController` | `preferencias(HttpSession)`, `salvar(Pref, HttpSession)` | Lê e grava o texto literário da sessão, até 500 caracteres. |
| `ChatbotController` | `perguntar(Pergunta, HttpSession)`, `perguntarNaVitrine(Pergunta, HttpSession)` | Recebe perguntas de até 1.000 caracteres. A vitrine aceita sessão anônima e a página de atendimento exige identificação. |
| `ChatbotController` | `feedback(Long id, Feedback, HttpSession)`, `erro(ResponseStatusException)` | Registra `util` para o dono da interação e devolve mensagens para falhas previsíveis. |
| `ChatbotService` | `perguntar(Long clienteId, String pergunta)` | Encaminha a pergunta e salva a interação quando existe cliente identificado. |
| `ChatbotService` | `responder(Long clienteId, String pergunta)`, `consultarCatalogo(Long clienteId, String pergunta, Busca)` | Aplica o encaminhamento de urgência, interpreta a intenção e busca candidatos quando pertinente. |
| `ChatbotService` | `perfil(Long clienteId)`, `afinidade(Livro, Perfil)`, `relevancia(Livro, Campo, List<String>)` | Calcula sinais de perfil local e correspondência por título, autor ou assunto. |
| `ChatbotService` | `montarResposta(Intencao, List<Livro>)`, `sugerirTemas(List<String>)` | Renderiza dados de livros confirmados e termos literários de estudo. |
| `SinopsesChatbot` | `buscar(Livro)` | Localiza a sinopse revisada pela combinação de título e autoria normalizados. |
| `OpenAiResponses` | `consultar(String instrucoes, Object dados, Class<T> tipo)` | Monta a requisição, lê `output[].content[]` e converte o JSON no tipo esperado. |
| `EstoqueRepository` | `buscarDisponiveisParaChatbot()`, `confirmarDisponiveisParaChatbot(List<Long> ids)` | Consulta somente entradas com quantidade positiva e carrega os livros associados. |
| `ChatbotInteracaoRepository` | `findTop40ByClienteIdAndUtilIsNotNullOrderByIdDesc(Long clienteId)` | Busca as últimas 40 interações avaliadas daquele cliente. |

## Fluxo, personalização e validação

1. O navegador envia a pergunta para `POST /api/chatbot/pergunta` na tela completa ou `POST /api/chatbot/vitrine` no balão. A tela completa oferece preferências e botões de avaliação. Na vitrine, uma sessão de chat existente permite personalização. A consulta anônima não cria uma interação de cliente.
2. Expressões claras de urgência, como a pergunta especificada sobre ataque cardíaco, recebem uma orientação local imediata. Para as demais perguntas, o modelo devolve intenção, campo e até seis termos. A classificação também pode identificar urgências fora das expressões locais. A mensagem de emergência indica o SAMU 192 no Brasil. [Ministério da Saúde](https://www.gov.br/saude/pt-br/assuntos/saude-de-a-a-z/i/infarto)
3. O Java normaliza caixa e acentos. A pesquisa aceita título exato normalizado, autoria por palavras completas e assunto a partir de título ou categoria. Para perguntas sobre conteúdo, a busca pode encontrar uma obra cadastrada mesmo quando seu estoque está zerado. A resposta usa uma sinopse revisada quando disponível e informa quando a obra carece de referência verificada. [Tolkien Estate](https://www.tolkienestate.com/writing/john-d-rateliff-the-hobbit/) [Orwell Foundation](https://www.orwellfoundation.com/the-orwell-foundation/orwell/books-by-orwell/nineteen-eighty-four/) [Dom Casmurro, Biblioteca Brasiliana USP](https://digital.bbm.usp.br/handle/bbm/4828) [Memórias Póstumas, Biblioteca Brasiliana USP](https://digital.bbm.usp.br/handle/bbm/4826)
4. Para recomendar, o Java exclui obras já compradas em pedidos aprovados, em transporte ou entregues. Ordena primeiro pela relevância da pergunta e, em empate, pela afinidade. Cada correspondência textual de título, autor ou categoria nas preferências vale 10 pontos. O histórico vale até cinco por categoria. O feedback mais recente de cada livro acrescenta oito pontos se positivo ou desconta 12 se negativo. Em um pedido aberto, só entram candidatos com afinidade positiva. Se faltarem sinais suficientes, o assistente pede título, autor ou assunto.
5. O modelo recebe até 12 candidatos com ID, título, autor e categoria. Pode escolher até três IDs ou devolver uma lista vazia. O Java descarta IDs fora da lista, elimina duplicidades, consulta novamente os selecionados no SQL Server e recompõe título, autor, categoria e preço com os dados do banco. A leitura de estoque representa o momento da confirmação.
6. Para uma recomendação identificada, o campo `contexto` recebe os IDs exibidos no formato `openai:recomendados:11,12`. O botão da tela completa envia `POST /api/chatbot/feedback/{id}` com o booleano `util`. Avaliações posteriores podem alterar a ordem dos candidatos para o mesmo cliente. O feedback vale para o conjunto de livros daquela resposta. Avaliações antigas sem IDs continuam no banco e nas evidências offline.

## Segurança e consumo

O cliente HTTP lê `OPENAI_API_KEY` diretamente do ambiente do processo Java. A chamada usa `POST https://api.openai.com/v1/responses`, `gpt-6-luna`, `store=false`, JSON UTF-8, `reasoning.effort=none` e até 450 tokens de saída por chamada. O timeout de conexão é de cinco segundos e o de leitura é de 30 segundos por chamada. O servidor traduz falhas de autenticação, quota, limite de requisições, conexão, indisponibilidade e respostas inválidas. Em erros HTTP do provedor, registra apenas o status e códigos técnicos permitidos. [Referência da Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create) [Documentação do GPT-6 Luna](https://developers.openai.com/api/docs/models/gpt-6-luna)

Uma pergunta normalmente usa uma chamada de interpretação. A seleção só usa a segunda se houver candidatos. O encaminhamento local de urgência usa zero. Não há repetição automática nem reenvio do histórico da conversa. Nome, e-mail cadastrado, cadastro do cliente, preferências brutas, pedidos e feedbacks ficam no sistema local. E-mails, CPF, números de cartão comuns e padrões comuns de telefone são removidos do texto enviado quando identificáveis. A filtragem não identifica toda informação pessoal em texto livre.

## Treinamento anterior e integração atual

O registro em `livraria_lora_v2/registro_treinamento.json` documenta Qwen2.5-1.5B-Instruct com ajuste LoRA, 14 exemplos, três épocas e 42 passos. O fluxo offline produzia datasets e incluía exemplos de feedback revisados por uma pessoa. O `Modelfile.v2` apontava para `livraria-ia-v2-q4.gguf`, usado pelo Ollama local.

A integração atual é inferência via API. As instruções, as consultas ao SQL Server e as notas de feedback influenciam cada requisição ou a seleção de seus candidatos. O GPT-6 Luna não é treinado pela aplicação e o código não cria jobs de fine-tuning nem envia os datasets anteriores.

## Execução

Use PowerShell na cópia, com Java 21, Maven, SQL Server local e a autenticação integrada do driver configurada. A chave deve estar presente no ambiente do terminal que inicia o processo.

```powershell
mvn compile
mvn spring-boot:run
```

Acesse `http://localhost:8080/chatbot` para a tela completa e `http://localhost:8080/` para o balão. Para executar só a suíte desta entrega, use os comandos abaixo.

```powershell
mvn '-Dtest=ChatbotServiceTest,OpenAiResponsesTest' test
mvn '-Dtest=ChatbotSqlServerIT' test
node --check src/main/resources/static/js/chatbot.js
node --check src/main/resources/static/js/script.js
```

A suíte SQL usa a base configurada, com DDL desabilitado e rollback após a execução. Ela pressupõe um cliente ativo sem pedidos, livros de tecnologia disponíveis e os dados existentes exigidos pelas consultas de regressão. Quando for necessário repetir apenas a verificação real do contrato, o comando abaixo usa uma chamada com texto sintético.

```powershell
mvn '-Dtest=OpenAiResponsesTest#contratoRealComUmaPerguntaSintetica' '-Dchatbot.teste-openai-real=true' test
```

## Limitações

O banco contém título, autoria, categoria, preço e estoque. As sinopses revisadas cobrem quatro obras. Perguntas específicas de interpretação ou sobre obras sem sinopse podem receber apenas os dados bibliográficos e a indicação de falta de fonte. A busca por assunto depende dos termos gerados e dos metadados cadastrados. A confirmação de estoque não efetua reserva. A identificação por e-mail preserva o mecanismo acadêmico do chatbot existente e não comprova posse da conta. Preferências e recomendações também não equivalem a uma conversa com memória entre mensagens.

## Cobertura dos testes

A execução final do Maven com Java 21 apresentou **23 testes aprovados**, sem falhas, erros ou testes ignorados. Foram 19 testes simulados, três de integração com o SQL Server e um de contrato real com GPT-6 Luna. Durante a integração, as duas primeiras tentativas reais retornaram HTTP 400. A tentativa final, com a entrada explicitamente identificada como JSON e o esforço de raciocínio desabilitado, retornou a classificação e o título esperados para “Vocês têm O Hobbit?”. O teste real validou o contrato HTTP. Os demais cenários semânticos usaram resultados simulados do modelo.

| Cenário solicitado | Verificação |
| --- | --- |
| 1. Recomendação existente | Catálogo simulado confirmou o preço e o título. IDs inventados, IDs fora da seleção e livros que ficaram sem estoque foram descartados. |
| 2. Dois perfis | Cliente com preferência por fantasia recebeu *O Hobbit*. Outro cliente recebeu *Algoritmos* pela categoria de uma compra entregue, com exclusão do livro comprado. |
| 3. Título, autor e assunto | Testes separados para *O Hobbit*, Tolkien e tecnologia. A vitrine anônima também consultou *O Hobbit* no SQL Server. |
| 4. Conteúdo | A resposta verificada de *O Hobbit* citou Bilbo e Smaug. *Use a Cabeça! Java* retornou a indicação de ausência de sinopse verificada. |
| 5. Ler no fundo do mar | A classificação simulada como fora do contexto produziu o redirecionamento educado, sem consultar estoque. |
| 6. Ataque cardíaco | A pergunta literal produziu orientação imediata para o SAMU 192 com zero chamadas ao provedor. |
| 7. Discos de freio para discos voadores | A classificação simulada como fora do contexto produziu o redirecionamento educado, sem consultar estoque. |
| 8. Livro inexistente | O título fictício *Manual do Marte Invisível* resultou em ausência de correspondência. |
| 9. Feedback positivo e negativo | Spring MVC registrou ambas as avaliações e uma consulta JDBC leu `false` e `true` na tabela real. O rollback reverteu os dados de teste. |
| 10. Uso do feedback | No SQL Server, a primeira rejeição mudou a recomendação seguinte. A avaliação positiva conservou a segunda opção no topo da consulta posterior. Um teste simulado também verificou a leitura de contextos antigos. |
| 11. Indisponibilidade | HTTP 503, tempo limite, quota e autenticação foram simulados. O teste MVC verificou a mensagem de indisponibilidade devolvida à vitrine. |
| 12. Regressão | Verificadas as telas de vitrine, chatbot e carrinho e as consultas de estoque, vendas, itens de pedidos, itens de troca, cupons e relatório por categoria. Os testes Selenium de checkout, pagamento, troca efetiva e gráficos com navegador ficaram fora da execução. |

Os dois arquivos JavaScript passaram em `node --check`. Após o rollback, uma consulta de conferência encontrou as mesmas 31 interações originais e zero registros no novo formato. Para a execução Maven em modo offline, o cache usado ficou em `target/chatbot-maven-cache`, na cópia do projeto.
