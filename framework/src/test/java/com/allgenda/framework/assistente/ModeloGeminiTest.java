package com.allgenda.framework.assistente;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// A tradução do pedido neutro para a API do Gemini e a leitura dos eventos do stream, sem chamar a API.
class ModeloGeminiTest {

    private final ModeloGemini modelo = new ModeloGemini("chave-de-teste", "gemini-de-teste", 2000);
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void semChaveNaoEstaConfigurado() {
        assertThat(new ModeloGemini("  ", "gemini-de-teste", 2000).configurado()).isFalse();
        assertThat(modelo.configurado()).isTrue();
    }

    @Test
    void oCorpoLevaAsInstrucoesOsPapeisEAsImagens() {
        PedidoAoModelo pedido = new PedidoAoModelo("Você é o tutor.", List.of(
                new PedidoAoModelo.Mensagem(PedidoAoModelo.Papel.USUARIO, List.of(
                        new PedidoAoModelo.Texto("<material_do_grupo>...</material_do_grupo>", true),
                        new PedidoAoModelo.Imagem(new byte[] {1, 2, 3}, "image/png"),
                        new PedidoAoModelo.Texto("Resuma a aula.", false))),
                new PedidoAoModelo.Mensagem(PedidoAoModelo.Papel.ASSISTENTE, List.of(new PedidoAoModelo.Texto("A aula...", false))),
                new PedidoAoModelo.Mensagem(PedidoAoModelo.Papel.USUARIO, List.of(new PedidoAoModelo.Texto("E a prova?", false)))));

        JsonNode corpo = json.readTree(modelo.corpo(pedido));

        assertThat(corpo.path("systemInstruction").path("parts").path(0).path("text").asString()).isEqualTo("Você é o tutor.");
        JsonNode conteudos = corpo.path("contents");
        assertThat(conteudos.size()).isEqualTo(3);
        assertThat(conteudos.path(0).path("role").asString()).isEqualTo("user");
        assertThat(conteudos.path(1).path("role").asString()).isEqualTo("model");
        JsonNode partes = conteudos.path(0).path("parts");
        assertThat(partes.path(0).path("text").asString()).contains("material_do_grupo");
        assertThat(partes.path(1).path("inlineData").path("mimeType").asString()).isEqualTo("image/png");
        assertThat(partes.path(1).path("inlineData").path("data").asString()).isEqualTo("AQID");
        assertThat(partes.path(2).path("text").asString()).isEqualTo("Resuma a aula.");
        assertThat(corpo.path("generationConfig").path("maxOutputTokens").asLong()).isEqualTo(2000);
    }

    @Test
    void cadaEventoEntregaOTextoDasPartesMenosOsPensamentos() {
        String evento = """
                {"candidates":[{"content":{"role":"model","parts":[
                  {"text":"pensando...","thought":true},{"text":"A aula "},{"text":"tratou de Strategy."}]}}]}""";
        assertThat(modelo.textoDoEvento(evento)).isEqualTo("A aula tratou de Strategy.");
        assertThat(modelo.textoDoEvento("{\"usageMetadata\":{}}")).isEmpty();
        assertThat(modelo.textoDoEvento("não é json")).isEmpty();
    }

    @Test
    void perguntaBloqueadaViraErroParaAPessoa() {
        assertThatThrownBy(() -> modelo.textoDoEvento("{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}"))
                .isInstanceOf(FalhaDoModeloException.class)
                .hasMessageContaining("recusou a pergunta");
    }

    @Test
    void oLimiteDoPlanoTemUmaMensagemPropria() {
        assertThat(ModeloGemini.mensagemPara(429)).contains("limite de uso");
        assertThat(ModeloGemini.mensagemPara(403)).contains("configuração inválida");
    }
}
