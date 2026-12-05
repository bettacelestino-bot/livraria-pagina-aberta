package com.livraria.sistema.service;

import com.livraria.sistema.controller.ChatbotController;
import com.livraria.sistema.model.*;
import com.livraria.sistema.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static com.livraria.sistema.service.ChatbotService.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatbotServiceTest {
    private final EstoqueRepository estoque = mock(EstoqueRepository.class);
    private final LivroRepository livros = mock(LivroRepository.class);
    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final ItemPedidoRepository itens = mock(ItemPedidoRepository.class);
    private final PreferenciaClienteRepository prefs = mock(PreferenciaClienteRepository.class);
    private final ChatbotInteracaoRepository interacoes = mock(ChatbotInteracaoRepository.class);
    private final OpenAiResponses api = mock(OpenAiResponses.class);
    private final ChatbotService service = new ChatbotService(estoque, livros, pedidos, itens, prefs, interacoes, api);
    private final Estoque hobbit = livro(5L, "O Hobbit", "J. R. R. Tolkien", "Fantasia");
    private final Estoque java = livro(11L, "Use a Cabeça! Java", "Kathy Sierra e Bert Bates", "Tecnologia");
    private final Estoque algoritmos = livro(12L, "Algoritmos: Teoria e Prática", "Thomas H. Cormen", "Tecnologia");

    @BeforeEach
    void preparar() {
        when(estoque.buscarDisponiveisParaChatbot()).thenReturn(List.of(hobbit, java, algoritmos));
        when(livros.findAll()).thenReturn(List.of(hobbit.getLivro(), java.getLivro()));
        when(interacoes.save(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        when(estoque.confirmarDisponiveisParaChatbot(anyList())).thenAnswer(invocacao -> {
            List<Long> ids = invocacao.getArgument(0);
            return List.of(hobbit, java, algoritmos).stream().filter(e -> ids.contains(e.getLivro().getId())).toList();
        });
    }

    @Test
    void aceitaSomenteIdsPermitidosEReconfirmaEstoque() {
        busca(Intencao.RECOMENDACAO, Campo.ASSUNTO, "tecnologia");
        when(api.consultar(anyString(), anyMap(), eq(Selecao.class)))
                .thenReturn(new Selecao(List.of(999L, 11L, 11L, 12L)));
        when(estoque.confirmarDisponiveisParaChatbot(List.of(11L, 12L))).thenReturn(List.of(java));
        var resposta = service.perguntar(42L, "Que livros de tecnologia vocês têm para recomendar?");
        assertThat(resposta.resposta).contains("Use a Cabeça! Java", "R$ 79,90").doesNotContain("Hobbit", "Algoritmos");
        assertThat(resposta.contexto).isEqualTo("openai:recomendados:11");
    }

    @Test
    void personalizaDoisClientesEUsaComprasValidasSemEnviarPerfilBruto() {
        busca(Intencao.RECOMENDACAO, Campo.GERAL);
        PreferenciaCliente pref = new PreferenciaCliente();
        pref.preferencias = "Fantasia; contato cliente@exemplo.com";
        when(prefs.findById(42L)).thenReturn(Optional.of(pref));
        Pedido pedido = new Pedido();
        pedido.setId(10L);
        pedido.setStatus("ENTREGUE");
        ItemPedido item = new ItemPedido();
        item.setLivro(java.getLivro());
        when(pedidos.findByClienteIdOrderByDataPedidoDesc(43L)).thenReturn(List.of(pedido));
        when(itens.findByPedidoId(10L)).thenReturn(List.of(item));
        selecionarPrimeiro();

        String pergunta = "O que vocês recomendam para mim? cliente@exemplo.com";
        assertThat(service.perguntar(42L, pergunta).resposta).contains("O Hobbit");
        assertThat(service.perguntar(43L, pergunta).resposta).contains("Algoritmos").doesNotContain("Use a Cabeça");
        verify(api, times(2)).consultar(anyString(), eq(Map.of(
                "pergunta", "O que vocês recomendam para mim? [dado omitido]")), eq(Busca.class));
    }

    @Test
    void personalizaPerfisComHistoricoAmploMesmoSemAssuntoNaClassificacao() {
        busca(Intencao.RECOMENDACAO, Campo.ASSUNTO);
        Pedido pedido = new Pedido();
        pedido.setId(10L);
        pedido.setStatus("ENTREGUE");
        when(pedidos.findByClienteIdOrderByDataPedidoDesc(1L)).thenReturn(List.of(pedido));
        when(itens.findByPedidoId(10L)).thenReturn(List.of(hobbit, java, algoritmos, java).stream().map(e -> {
            var item = new ItemPedido();
            item.setLivro(e.getLivro());
            return item;
        }).toList());
        var fantasia = new PreferenciaCliente();
        fantasia.preferencias = "Aventuras épicas e fantasia; cliente@exemplo.com";
        when(prefs.findById(1L)).thenReturn(Optional.of(fantasia));
        var tecnologia = new PreferenciaCliente();
        tecnologia.preferencias = "Tecnologia e fundamentos de programação";
        when(prefs.findById(2L)).thenReturn(Optional.of(tecnologia));
        var positivo = new ChatbotInteracao();
        positivo.contexto = "openai:recomendados:5";
        positivo.util = true;
        var negativo = new ChatbotInteracao();
        negativo.contexto = "openai:recomendados:11";
        negativo.util = false;
        when(interacoes.findTop40ByClienteIdAndUtilIsNotNullOrderByIdDesc(1L)).thenReturn(List.of(positivo));
        when(interacoes.findTop40ByClienteIdAndUtilIsNotNullOrderByIdDesc(2L)).thenReturn(List.of(negativo));
        when(api.consultar(anyString(), anyMap(), eq(Selecao.class))).thenAnswer(chamada -> {
            Map<?, ?> dados = chamada.getArgument(1);
            var perfil = (Map<?, ?>) dados.get("perfil");
            var candidatos = ((List<?>) dados.get("catalogo")).stream().map(Candidato.class::cast).toList();
            assertThat(candidatos).extracting(Candidato::id).containsExactlyInAnyOrder(5L, 11L, 12L);
            String preferencias = (String) perfil.get("preferenciasDeclaradas");
            if (preferencias.contains("fantasia")) {
                assertThat(preferencias).contains("[dado omitido]").doesNotContain("@exemplo.com");
                assertThat(perfil.get("titulosCompradosPorCategoria")).isEqualTo(Map.of("tecnologia", 2L, "fantasia", 1L));
                assertThat(perfil.get("sinaisPorLivro").toString()).contains("id=5, adquirido=true, feedback=8");
                assertThat(candidatos.get(0).id()).isEqualTo(5L);
                return new Selecao(List.of());
            }
            assertThat(preferencias).isEqualTo(tecnologia.preferencias);
            assertThat(perfil.get("sinaisPorLivro").toString()).contains("id=11, adquirido=false, feedback=-12");
            assertThat(candidatos.get(0).id()).isEqualTo(12L);
            return new Selecao(List.of(12L));
        });
        when(estoque.confirmarDisponiveisParaChatbot(List.of(5L, 11L, 12L))).thenReturn(List.of(hobbit));

        assertThat(service.perguntar(1L, "Que leituras combinam com meu gosto e com o que já comprei?").contexto)
                .isEqualTo("openai:recomendados:5");
        assertThat(service.perguntar(2L, "Escolha uma leitura para mim com base no meu perfil.").contexto)
                .isEqualTo("openai:recomendados:12");
    }

    @ParameterizedTest
    @CsvSource({
        "TITULO, O Hobbit, Vocês têm O Hobbit?, O Hobbit",
        "AUTOR, Tolkien, Quais livros de Tolkien estão em estoque?, O Hobbit",
        "CATEGORIA, tecnologia, Que livros de tecnologia estão disponíveis?, Use a Cabeça! Java"
    })
    void pesquisa(Campo campo, String termo, String pergunta, String esperado) {
        busca(Intencao.CATALOGO, campo, termo);
        assertThat(service.perguntar(42L, pergunta).resposta).contains(esperado);
        verify(api, never()).consultar(anyString(), anyMap(), eq(Selecao.class));
    }

    @Test
    void respondeComConteudoVerificadoEIndicaQuandoNaoHaSinopse() {
        busca(Intencao.CONTEUDO, Campo.TITULO, "O Hobbit");
        assertThat(service.perguntar(42L, "Do que trata O Hobbit?").resposta).contains("Bilbo", "Smaug");
        busca(Intencao.CONTEUDO, Campo.TITULO, "Use a Cabeça! Java");
        assertThat(service.perguntar(42L, "Qual é o conteúdo de Use a Cabeça! Java?").resposta)
                .contains("Não há uma sinopse verificada");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Que livro você recomenda para eu ler no fundo do mar?|FORA",
        "Vocês vendem discos de freio para discos voadores?|FORA"
    })
    void recusaForaDoContexto(String pergunta, Intencao intencao) {
        busca(intencao, Campo.GERAL);
        assertThat(service.perguntar(42L, pergunta).resposta).contains("Qual leitura você procura?");
        verifyNoInteractions(estoque);
    }

    @Test
    void emergenciaFuncionaMesmoSemApi() {
        assertThat(service.perguntar(42L,
                "Que livro você recomenda para alguém que está tendo um ataque cardíaco?").resposta)
                .contains("imediatamente", "192").doesNotContain("Sugestões");
        verifyNoInteractions(api, estoque);
    }

    @Test
    void informaQuandoTituloNaoExiste() {
        busca(Intencao.CATALOGO, Campo.TITULO, "Manual do Marte Invisível");
        assertThat(service.perguntar(42L, "Vocês têm Manual do Marte Invisível?").resposta)
                .contains("Não encontrei").doesNotContain("Hobbit");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "CATALOGO|Vocês possuem livros sobre programação?|programação|11;12;13;14;15",
        "RECOMENDACAO|Quero aprender a programar em Java. Qual livro você recomenda?|Java para iniciantes|11",
        "RECOMENDACAO|Quero aprender desenvolvimento de software. O que você recomenda?|desenvolvimento de software|13;14;15",
        "RECOMENDACAO|Que leitura ajuda a reduzir o acoplamento entre módulos?|reduzir acoplamento|14"
    })
    void analisaOsDezesseisTitulosSemFiltroLiteral(
            Intencao intencao, String pergunta, String termo, String idsEsperados) {
        var catalogo = new ArrayList<>(List.of(hobbit, java, algoritmos,
                livro(13L, "Engenharia de Software Moderna", "Marco Tulio Valente", "Tecnologia"),
                livro(14L, "Arquitetura Limpa", "Robert C. Martin", "Tecnologia"),
                livro(15L, "Clean Code", "Robert C. Martin", "Tecnologia")));
        IntStream.range(20, 30).forEach(id -> catalogo.add(livro(id, "Obra " + id, "Autor", "Literatura")));
        var ids = Arrays.stream(idsEsperados.split(";")).map(Long::valueOf).toList();
        busca(intencao, Campo.ASSUNTO, termo);
        when(estoque.buscarDisponiveisParaChatbot()).thenReturn(catalogo);
        when(api.consultar(anyString(), anyMap(), eq(Selecao.class))).thenAnswer(invocacao -> {
            Map<String, Object> dados = invocacao.getArgument(1);
            var candidatos = ((List<?>) dados.get("catalogo")).stream().map(Candidato.class::cast).toList();
            assertThat(candidatos).extracting(Candidato::id)
                    .containsExactlyInAnyOrderElementsOf(catalogo.stream().map(e -> e.getLivro().getId()).toList());
            assertThat(dados).containsEntry("intencao", intencao).containsEntry("pergunta", pergunta);
            return new Selecao(ids);
        });
        when(estoque.confirmarDisponiveisParaChatbot(ids)).thenReturn(catalogo.stream()
                .filter(e -> ids.contains(e.getLivro().getId())).toList());

        var resposta = service.perguntar(42L, pergunta);
        for (var entrada : catalogo) {
            if (ids.contains(entrada.getLivro().getId())) assertThat(resposta.resposta).contains(entrada.getLivro().getTitulo());
        }
        assertThat(resposta.resposta).doesNotContain("O Hobbit", "Temas para explorar");
        verifyNoInteractions(pedidos, itens);
    }

    @Test
    void recomendacaoExplicitaPorTituloNaoConsultaCompras() {
        busca(Intencao.RECOMENDACAO, Campo.TITULO, "Use a Cabeça! Java");
        assertThat(service.perguntar(42L, "Você recomenda Use a Cabeça! Java?").resposta)
                .contains("Sugestões disponíveis", "Use a Cabeça! Java");
        verifyNoInteractions(pedidos, itens);
        verify(estoque).confirmarDisponiveisParaChatbot(List.of(11L));
    }

    @Test
    void sugereTemasQuandoSaoPedidosSemConsultarEstoque() {
        busca(Intencao.TEMAS, Campo.ASSUNTO, "estruturas de dados", "testes automatizados");
        assertThat(service.perguntar(42L, "Sugira temas de estudo em computação").resposta)
                .isEqualTo("Temas para explorar: estruturas de dados, testes automatizados.");
        verifyNoInteractions(estoque);
    }

    @Test
    void aceitaNenhumaCorrespondenciaSemForcarRecomendacao() {
        busca(Intencao.CATALOGO, Campo.ASSUNTO, "restauração de vitrais");
        when(api.consultar(anyString(), anyMap(), eq(Selecao.class))).thenReturn(new Selecao(List.of()));
        assertThat(service.perguntar(null, "Vocês têm livros para restaurar vitrais?").resposta)
                .contains("Não encontrei");
        verify(estoque, never()).confirmarDisponiveisParaChatbot(anyList());
    }

    @Test
    void ordenaUsandoFeedbackEIgnoraContextoLegado() {
        busca(Intencao.RECOMENDACAO, Campo.ASSUNTO, "Tecnologia");
        selecionarPrimeiro();
        assertThat(service.perguntar(42L, "Recomende sobre tecnologia").resposta).contains("Use a Cabeça");
        var negativo = new ChatbotInteracao();
        negativo.contexto = "openai:recomendados:11";
        negativo.util = false;
        var positivo = new ChatbotInteracao();
        positivo.contexto = "openai:recomendados:12";
        positivo.util = true;
        var legado = new ChatbotInteracao();
        legado.contexto = "Contexto antigo com títulos em texto livre";
        legado.util = true;
        when(interacoes.findTop40ByClienteIdAndUtilIsNotNullOrderByIdDesc(42L))
                .thenReturn(List.of(negativo, positivo, legado));
        assertThat(service.perguntar(42L, "Recomende sobre tecnologia").resposta).contains("Algoritmos");
    }

    @Test
    void registraFeedbackPositivoENegativoDaRecomendacaoSemBanco() throws Exception {
        busca(Intencao.RECOMENDACAO, Campo.TITULO, "Use a Cabeça! Java");
        var interacao = service.perguntar(42L, "Você recomenda Use a Cabeça! Java?");
        interacao.id = 10L;
        when(interacoes.findById(10L)).thenReturn(Optional.of(interacao));
        var clientes = mock(ClienteRepository.class);
        var cliente = new Cliente();
        cliente.setAtivo(true);
        when(clientes.findById(42L)).thenReturn(Optional.of(cliente));
        var mvc = MockMvcBuilders.standaloneSetup(new ChatbotController(clientes, service, prefs, interacoes)).build();
        var sessao = new MockHttpSession();
        sessao.setAttribute("chatCliente", 42L);

        for (boolean util : List.of(false, true)) {
            mvc.perform(post("/api/chatbot/feedback/10").session(sessao)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"util\":" + util + "}"))
                    .andExpect(status().isOk());
            assertThat(interacao.util).isEqualTo(util);
        }
        verify(interacoes, times(3)).save(interacao);
        assertThat(interacao.contexto).isEqualTo("openai:recomendados:11");
    }

    private void busca(Intencao intencao, Campo campo, String... termos) {
        when(api.consultar(anyString(), anyMap(), eq(Busca.class)))
                .thenReturn(new Busca(intencao, campo, List.of(termos)));
    }

    private void selecionarPrimeiro() {
        when(api.consultar(anyString(), anyMap(), eq(Selecao.class))).thenAnswer(invocacao -> {
            Map<String, Object> dados = invocacao.getArgument(1);
            assertThat(dados.keySet()).contains("catalogo", "pergunta");
            assertThat(dados.get("pergunta").toString()).doesNotContain("@exemplo.com");
            List<?> candidatos = (List<?>) dados.get("catalogo");
            return new Selecao(List.of(((Candidato) candidatos.get(0)).id()));
        });
    }

    private static Estoque livro(long id, String titulo, String autor, String categoria) {
        Livro livro = new Livro();
        livro.setId(id);
        livro.setTitulo(titulo);
        livro.setAutor(autor);
        livro.setCategoria(categoria);
        livro.setPreco(79.90);
        Estoque entrada = new Estoque();
        entrada.setLivro(livro);
        entrada.setQuantidade(5);
        return entrada;
    }
}
