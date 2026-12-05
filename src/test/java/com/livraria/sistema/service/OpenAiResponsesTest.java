package com.livraria.sistema.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.SocketTimeoutException;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiResponsesTest {
    private static final String URL = "https://api.openai.com/v1/responses";
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
    private final OpenAiResponses api = new OpenAiResponses(new ObjectMapper(), builder, () -> "chave-simulada");

    @Test
    void montaRequisicaoUtf8SemArmazenamentoELeOutputText() {
        servidor.expect(requestTo(URL))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer chave-simulada"))
                .andExpect(header("Content-Type", "application/json;charset=UTF-8"))
                .andExpect(jsonPath("$.model").value("gpt-6-luna"))
                .andExpect(jsonPath("$.store").value(false))
                .andExpect(jsonPath("$.max_output_tokens").value(450))
                .andExpect(jsonPath("$.reasoning.effort").value("none"))
                .andExpect(jsonPath("$.input").value("Dados em JSON:\n{\"pergunta\":\"Você lê ficção?\"}"))
                .andRespond(withSuccess("""
                        {"status":"completed","output":[{"type":"reasoning"},
                        {"type":"message","content":[{"type":"output_text","text":"{\\"ids\\":[5]}"}]}]}
                        """, MediaType.APPLICATION_JSON));
        assertThat(api.consultar("Selecione em JSON", Map.of("pergunta", "Você lê ficção?"),
                ChatbotService.Selecao.class).ids()).containsExactly(5L);
        servidor.verify();
    }

    @ParameterizedTest
    @CsvSource({
        "401, invalid_api_key, autenticação",
        "403, forbidden, autenticação",
        "429, insufficient_quota, créditos",
        "429, rate_limit_exceeded, limite",
        "503, server_error, indisponível"
    })
    void traduzFalhasSemExporRespostaDoProvedor(int status, String codigo, String esperado) {
        servidor.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.valueOf(status))
                .body("{\"error\":{\"code\":\"" + codigo + "\",\"message\":\"interno-simulado\"}}"));
        assertThatThrownBy(() -> api.consultar("JSON", Map.of(), ChatbotService.Busca.class))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining(esperado)
                .hasMessageNotContaining("interno-simulado");
        servidor.verify();
    }

    @Test
    void timeoutViraErroDeConexao() {
        servidor.expect(requestTo(URL)).andRespond(withException(new SocketTimeoutException("simulado")));
        assertThatThrownBy(() -> api.consultar("JSON", Map.of(), ChatbotService.Busca.class))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("conectar");
        servidor.verify();
    }

    @Test
    void respostaIncompletaNaoViraRecomendacao() {
        servidor.expect(requestTo(URL)).andRespond(withSuccess("{\"status\":\"incomplete\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> api.consultar("JSON", Map.of(), ChatbotService.Busca.class))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("incompleta");
        servidor.verify();
    }

    @Test
    @EnabledIfSystemProperty(named = "chatbot.teste-openai-real", matches = "true")
    void contratoRealComUmaPerguntaSintetica() {
        var cliente = new OpenAiResponses(new ObjectMapper());
        var resposta = cliente.consultar(
                "Retorne somente JSON no formato {\"intencao\":\"CATALOGO\",\"campo\":\"TITULO\",\"termos\":[\"título consultado\"]}.",
                Map.of("pergunta", "Vocês têm O Hobbit?"), ChatbotService.Busca.class);
        assertThat(resposta.intencao()).isEqualTo(ChatbotService.Intencao.CATALOGO);
        assertThat(resposta.campo()).isEqualTo(ChatbotService.Campo.TITULO);
        assertThat(resposta.termos()).containsExactly("O Hobbit");
    }
}
