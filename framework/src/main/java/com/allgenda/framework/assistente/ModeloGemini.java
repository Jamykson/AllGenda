package com.allgenda.framework.assistente;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.function.Consumer;
import java.util.stream.Stream;

// Gera as respostas do assistente com a API do Gemini (Google), em streaming (Server-Sent Events), pela API REST
// e sem SDK. É a alternativa à Anthropic: vale quando app.assistente.fornecedor=gemini. Sem a chave
// (app.assistente.gemini.chave, vinda de GEMINI_API_KEY), o back-end sobe normalmente e o assistente fica
// indisponível. A tradução do pedido neutro: as instruções vão em systemInstruction, USUARIO vira "user" e
// ASSISTENTE vira "model", e as imagens vão em base64 (inlineData). A marcação de cache do material é recurso
// da Anthropic e aqui é ignorada.
@Component
@ConditionalOnProperty(name = "app.assistente.fornecedor", havingValue = "gemini")
public class ModeloGemini implements ModeloDeLinguagem {

    private static final Logger log = LoggerFactory.getLogger(ModeloGemini.class);
    private static final String ENDERECO = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final Duration TEMPO_MAXIMO = Duration.ofMinutes(2);

    private final String chave; // vazia sem configuração
    private final String modelo;
    private final long maximoDeTokens;
    private final HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public ModeloGemini(@Value("${app.assistente.gemini.chave:}") String chave,
                        @Value("${app.assistente.gemini.modelo:gemini-3.5-flash-lite}") String modelo,
                        @Value("${app.assistente.max-tokens}") long maximoDeTokens) {
        this.chave = chave == null ? "" : chave.strip();
        this.modelo = modelo;
        this.maximoDeTokens = maximoDeTokens;
    }

    @Override
    public boolean configurado() {
        return !chave.isEmpty();
    }

    @Override
    public void responder(PedidoAoModelo pedido, Consumer<String> aoReceberTexto) {
        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(ENDERECO + URLEncoder.encode(modelo, StandardCharsets.UTF_8) + ":streamGenerateContent?alt=sse"))
                .timeout(TEMPO_MAXIMO)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", chave)
                .POST(HttpRequest.BodyPublishers.ofString(corpo(pedido), StandardCharsets.UTF_8))
                .build();
        HttpResponse<Stream<String>> resposta;
        try {
            resposta = cliente.send(requisicao, HttpResponse.BodyHandlers.ofLines());
        }
        catch (IOException e) {
            log.warn("Falha de rede ao falar com a API do Gemini: {}", e.getMessage());
            throw new FalhaDoModeloException("Não foi possível falar com o serviço do assistente. Tente de novo.", e);
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FalhaDoModeloException("A resposta foi interrompida. Tente de novo.", e);
        }
        // o try fecha a conexão também quando aoReceberTexto falha (ex: o cliente desconectou)
        try (Stream<String> linhas = resposta.body()) {
            if (resposta.statusCode() != 200) {
                String detalhe = linhas.reduce("", (a, b) -> a + b);
                log.warn("A API do Gemini recusou o pedido do assistente (HTTP {}): {}", resposta.statusCode(), detalhe);
                throw new FalhaDoModeloException(mensagemPara(resposta.statusCode()));
            }
            linhas.filter(linha -> linha.startsWith("data:"))
                    .map(linha -> textoDoEvento(linha.substring("data:".length()).strip()))
                    .filter(texto -> !texto.isEmpty())
                    .forEach(aoReceberTexto);
        }
    }

    static String mensagemPara(int status) {
        return switch (status) {
            case 429 -> "O assistente atingiu o limite de uso do serviço. Tente de novo mais tarde.";
            case 500, 503 -> "O assistente está sobrecarregado no momento. Tente de novo em instantes.";
            case 400, 401, 403, 404 -> "O assistente está com a configuração inválida. Avise quem mantém o AllGenda.";
            default -> "Não foi possível gerar a resposta. Tente de novo.";
        };
    }

    // o corpo do pedido, no formato da API generateContent
    String corpo(PedidoAoModelo pedido) {
        ObjectNode corpo = json.createObjectNode();
        corpo.putObject("systemInstruction").putArray("parts").addObject().put("text", pedido.instrucoes());
        ArrayNode conteudos = corpo.putArray("contents");
        for (PedidoAoModelo.Mensagem mensagem : pedido.mensagens()) {
            ObjectNode conteudo = conteudos.addObject();
            conteudo.put("role", mensagem.papel() == PedidoAoModelo.Papel.USUARIO ? "user" : "model");
            ArrayNode partes = conteudo.putArray("parts");
            for (PedidoAoModelo.Bloco bloco : mensagem.blocos()) {
                switch (bloco) {
                    case PedidoAoModelo.Texto texto -> partes.addObject().put("text", texto.texto());
                    case PedidoAoModelo.Imagem imagem -> partes.addObject().putObject("inlineData")
                            .put("mimeType", imagem.contentType())
                            .put("data", Base64.getEncoder().encodeToString(imagem.conteudo()));
                }
            }
        }
        corpo.putObject("generationConfig").put("maxOutputTokens", maximoDeTokens);
        return json.writeValueAsString(corpo);
    }

    // o texto de um evento do stream; recusa por segurança vira erro para a pessoa
    String textoDoEvento(String dados) {
        JsonNode evento;
        try {
            evento = json.readTree(dados);
        }
        catch (JacksonException e) {
            log.warn("Evento inesperado da API do Gemini: {}", dados);
            return "";
        }
        if (evento.path("promptFeedback").has("blockReason")) {
            throw new FalhaDoModeloException("O serviço do assistente recusou a pergunta. Tente perguntar de outro jeito.");
        }
        StringBuilder texto = new StringBuilder();
        for (JsonNode parte : evento.path("candidates").path(0).path("content").path("parts")) {
            if (!parte.path("thought").asBoolean(false)) {
                texto.append(parte.path("text").asString(""));
            }
        }
        return texto.toString();
    }
}
