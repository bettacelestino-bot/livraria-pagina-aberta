package com.livraria.sistema.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=none", "spring.jpa.show-sql=false", "debug=false"})
@AutoConfigureMockMvc
@Transactional
class ChatbotSqlServerIT {
    @Autowired MockMvc mvc;
    @Autowired ChatbotService chatbot;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @MockBean OpenAiResponses openAi;

    @Test
    void gravaFeedbacksEUsaOrdenacaoNaProximaRecomendacao() throws Exception {
        Long cliente = jdbc.queryForObject("""
                SELECT TOP (1) c.id FROM clientes c WHERE c.ativo=1
                AND NOT EXISTS (SELECT 1 FROM pedidos p WHERE p.cliente_id=c.id)
                ORDER BY c.id
                """, Long.class);
        MockHttpSession sessao = new MockHttpSession();
        sessao.setAttribute("chatCliente", cliente);
        when(openAi.consultar(anyString(), anyMap(), eq(ChatbotService.Busca.class)))
                .thenReturn(new ChatbotService.Busca(ChatbotService.Intencao.RECOMENDACAO,
                        ChatbotService.Campo.ASSUNTO, List.of("tecnologia")));
        when(openAi.consultar(anyString(), anyMap(), eq(ChatbotService.Selecao.class)))
                .thenAnswer(chamada -> {
                    Map<?, ?> dados = chamada.getArgument(1);
                    List<?> candidatos = (List<?>) dados.get("catalogo");
                    return new ChatbotService.Selecao(List.of(((ChatbotService.Candidato) candidatos.get(0)).id()));
                });
        var primeira = chatbot.perguntar(cliente, "Recomende algum livro de tecnologia");
        feedback(sessao, primeira.id, false);
        var segunda = chatbot.perguntar(cliente, "Recomende algum livro de tecnologia");
        feedback(sessao, segunda.id, true);
        em.flush();
        em.clear();
        assertThat(primeira.contexto).isNotEqualTo(segunda.contexto);
        assertThat(jdbc.queryForObject("select util from chatbot_interacoes where id=?", Boolean.class, primeira.id)).isFalse();
        assertThat(jdbc.queryForObject("select util from chatbot_interacoes where id=?", Boolean.class, segunda.id)).isTrue();
        assertThat(chatbot.perguntar(cliente, "Recomende algum livro de tecnologia").contexto).isEqualTo(segunda.contexto);
    }

    @Test
    void carregaTelasEConsultasDeRegressaoSemEscritas() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"));
        mvc.perform(get("/chatbot")).andExpect(status().isOk()).andExpect(view().name("chatbot"));
        mvc.perform(get("/carrinho")).andExpect(status().isOk());
        Long livro = jdbc.queryForObject("select top (1) livro_id from estoques where quantidade > 0", Long.class);
        mvc.perform(get("/carrinho/livro/{id}", livro)).andExpect(status().isOk());
        mvc.perform(get("/carrinho/validar-estoque/{id}", livro).param("quantidade", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.disponivel").value(true));
        mvc.perform(get("/pedidos/listar")).andExpect(status().isOk());
        Long pedido = jdbc.queryForObject("select top (1) id from pedidos", Long.class);
        mvc.perform(get("/pedidos/{id}/itens", pedido)).andExpect(status().isOk());
        mvc.perform(get("/pedidos/{id}/troca/itens", pedido)).andExpect(status().isOk());
        Long cliente = jdbc.queryForObject("select top (1) id from clientes where ativo=1", Long.class);
        mvc.perform(get("/cupons/cliente/{id}", cliente)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/relatorios/vendas-categoria").param("inicio", "2026-01-01")
                .param("fim", "2026-12-31")).andExpect(status().isOk());
    }

    @Test
    void vitrineAnonimaUsaOEstoqueDoSqlServerEExibeFalhaDoProvedor() throws Exception {
        when(openAi.consultar(anyString(), anyMap(), eq(ChatbotService.Busca.class)))
                .thenReturn(new ChatbotService.Busca(ChatbotService.Intencao.CATALOGO,
                        ChatbotService.Campo.TITULO, List.of("O Hobbit")))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "O serviço de IA está indisponível. Tente mais tarde."));
        String corpo = "{\"pergunta\":\"Vocês têm O Hobbit?\"}";
        mvc.perform(post("/api/chatbot/vitrine").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.resposta").value(org.hamcrest.Matchers.containsString("O Hobbit")));
        mvc.perform(post("/api/chatbot/vitrine").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("O serviço de IA está indisponível. Tente mais tarde."));
    }

    private void feedback(MockHttpSession sessao, Long id, boolean util) throws Exception {
        mvc.perform(post("/api/chatbot/feedback/{id}", id).session(sessao)
                .contentType(MediaType.APPLICATION_JSON).content("{\"util\":" + util + "}"))
                .andExpect(status().isOk());
    }
}
