package com.livraria.sistema.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Supplier;

@Component
public class OpenAiResponses {
    private static final Logger LOG = LoggerFactory.getLogger(OpenAiResponses.class);
    private final RestClient api;
    private final ObjectMapper json;
    private final Supplier<String> chave;

    @Autowired
    public OpenAiResponses(ObjectMapper json) {
        this(json, builderComTimeout(), () -> System.getenv("OPENAI_API_KEY"));
    }

    OpenAiResponses(ObjectMapper json, RestClient.Builder builder, Supplier<String> chave) {
        this.json = json;
        this.chave = chave;
        this.api = builder.baseUrl("https://api.openai.com/v1").build();
    }

    private static RestClient.Builder builderComTimeout() {
        var timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(5000);
        timeouts.setReadTimeout(30000);
        return RestClient.builder().requestFactory(timeouts);
    }

    <T> T consultar(String instrucoes, Object dados, Class<T> tipo) {
        String token = chave.get();
        if (token == null || token.isBlank()) {
            throw indisponivel("O assistente está sem configuração de acesso à IA.");
        }
        try {
            byte[] corpo = json.writeValueAsBytes(Map.of(
                    "model", "gpt-6-luna",
                    "store", false,
                    "max_output_tokens", 450,
                    "reasoning", Map.of("effort", "none"),
                    "instructions", instrucoes,
                    "input", "Dados em JSON:\n" + json.writeValueAsString(dados),
                    "text", Map.of("format", Map.of("type", "json_object"))));
            byte[] resposta = api.post().uri("/responses")
                    .contentType(new MediaType("application", "json", StandardCharsets.UTF_8))
                    .headers(h -> h.setBearerAuth(token.strip()))
                    .body(corpo).retrieve().body(byte[].class);
            JsonNode envelope = resposta == null ? json.nullNode() : json.readTree(resposta);
            if ("completed".equals(envelope.path("status").asText())) {
                var texto = new StringBuilder();
                for (JsonNode item : envelope.path("output")) {
                    if (!"message".equals(item.path("type").asText())) continue;
                    for (JsonNode parte : item.path("content")) {
                        if ("output_text".equals(parte.path("type").asText())) {
                            texto.append(parte.path("text").asText());
                        }
                    }
                }
                if (!texto.isEmpty()) {
                    T resultado = json.readValue(texto.toString(), tipo);
                    if (resultado != null) return resultado;
                }
            }
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            var erro = erroDoProvedor(e);
            String codigo = erro.path("code").asText();
            LOG.warn("Responses API retornou HTTP {} (código {}, parâmetro {})",
                    status, metadadoSeguro(codigo), metadadoSeguro(erro.path("param").asText()));
            if (status == 401 || status == 403) {
                throw indisponivel("O serviço de IA recusou a autenticação do assistente.");
            }
            if (status == 402 || (status == 429
                    && ("insufficient_quota".equals(codigo) || "billing_hard_limit_reached".equals(codigo)))) {
                throw indisponivel("O assistente está temporariamente sem créditos de IA.");
            }
            if (status == 429) {
                throw indisponivel("O serviço de IA atingiu seu limite de uso. Tente mais tarde.");
            }
            throw indisponivel("O serviço de IA está indisponível. Tente mais tarde.");
        } catch (RestClientException e) {
            throw indisponivel("Não foi possível conectar ao serviço de IA. Tente mais tarde.");
        } catch (JsonProcessingException e) {
            throw indisponivel("O serviço de IA devolveu uma resposta inválida. Tente novamente.");
        } catch (java.io.IOException e) {
            throw indisponivel("Não foi possível ler a resposta do serviço de IA.");
        }
        throw indisponivel("O serviço de IA devolveu uma resposta incompleta. Tente novamente.");
    }

    private JsonNode erroDoProvedor(RestClientResponseException e) {
        try {
            return json.readTree(e.getResponseBodyAsString()).path("error");
        } catch (JsonProcessingException eJson) {
            return json.nullNode();
        }
    }

    private String metadadoSeguro(String valor) {
        return switch (valor) {
            case "model", "text.format", "text.format.type", "max_output_tokens", "store", "instructions",
                 "model_not_found", "invalid_api_key", "unsupported_parameter", "unsupported_value",
                 "invalid_value", "insufficient_quota", "billing_hard_limit_reached", "rate_limit_exceeded",
                 "forbidden", "server_error" -> valor;
            default -> "não informado";
        };
    }

    private ResponseStatusException indisponivel(String mensagem) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, mensagem);
    }
}
