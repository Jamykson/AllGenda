package com.allgenda.aplicacao.rpgenda;

import com.allgenda.framework.assistente.ModeloDeLinguagem;
import com.allgenda.framework.assistente.PedidoAoModelo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// O cronista responde por SSE com o material da campanha. O modelo de linguagem é falso: registra o pedido.
@Import(AssistenteIntegrationTest.Configuracao.class)
class AssistenteIntegrationTest extends IntegracaoRpgenda {

    static class ModeloFalso implements ModeloDeLinguagem {
        final List<PedidoAoModelo> pedidos = new ArrayList<>();

        @Override
        public boolean configurado() {
            return true;
        }

        @Override
        public void responder(PedidoAoModelo pedido, Consumer<String> aoReceberTexto) {
            pedidos.add(pedido);
            aoReceberTexto.accept("Que aventura ");
            aoReceberTexto.accept("memorável!");
        }
    }

    @TestConfiguration
    static class Configuracao {
        @Bean
        @Primary
        ModeloFalso modeloFalso() {
            return new ModeloFalso();
        }
    }

    @Autowired ModeloFalso modelo;

    private String campanhaId;
    private String sessaoBarovia;
    private String sessaoVallaki;

    @BeforeEach
    void criarMesa() throws Exception {
        modelo.pedidos.clear();
        campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);
        sessaoBarovia = criar("/api/sessoes", "{\"campanhaId\":\"" + campanhaId + "\",\"data\":\"2026-10-20\",\"horario\":\"19:00\","
                + "\"titulo\":\"Chegada\",\"modalidade\":\"PRESENCIAL\",\"arco\":\"Barovia\"}", mestre);
        sessaoVallaki = criar("/api/sessoes", "{\"campanhaId\":\"" + campanhaId + "\",\"data\":\"2026-10-27\",\"horario\":\"19:00\","
                + "\"titulo\":\"O Festival\",\"modalidade\":\"ONLINE\",\"arco\":\"Vallaki\"}", mestre);
        criar("/api/anotacoes", "{\"encontroId\":\"" + sessaoBarovia + "\",\"conteudo\":\"Cruzamos a névoa de Barovia\"}", mestre);
        criar("/api/anotacoes", "{\"encontroId\":\"" + sessaoVallaki + "\",\"conteudo\":\"O burgomestre deu uma festa\"}", aventureiro);
        criar("/api/anotacoes", "{\"encontroId\":\"" + sessaoVallaki + "\",\"conteudo\":\"Segredo só meu\",\"visibilidade\":\"PRIVADA\"}", aventureiro);
    }

    private RequestBuilder pergunta(String caminho, Pessoa quem) {
        return comToken(post(caminho).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_PROBLEM_JSON)
                .content("{\"mensagens\":[{\"papel\":\"USUARIO\",\"texto\":\"Relembre a história\"}]}"), quem);
    }

    private String respostaCompleta(RequestBuilder pergunta) throws Exception {
        MvcResult iniciado = mvc.perform(pergunta).andExpect(request().asyncStarted()).andReturn();
        return mvc.perform(asyncDispatch(iniciado)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String material(PedidoAoModelo pedido) {
        StringBuilder texto = new StringBuilder();
        for (PedidoAoModelo.Bloco bloco : pedido.mensagens().getFirst().blocos()) {
            if (bloco instanceof PedidoAoModelo.Texto t) {
                texto.append(t.texto()).append('\n');
            }
        }
        return texto.toString();
    }

    @Test
    void pelaPaginaDaSessaoOCronistaSoVeOArcoDelaESemAsPrivadas() throws Exception {
        String corpo = respostaCompleta(pergunta("/api/sessoes/" + sessaoVallaki + "/assistente", mestre));

        assertThat(corpo).containsSubsequence("event:texto", "Que aventura ", "event:texto", "memorável!", "event:fim");
        PedidoAoModelo pedido = modelo.pedidos.getFirst();
        assertThat(pedido.instrucoes()).contains("Cronista", "A Maldição de Strahd", "O Festival · Vallaki");
        String material = material(pedido);
        assertThat(material).contains("O burgomestre deu uma festa");
        assertThat(material).doesNotContain("Cruzamos a névoa de Barovia");   // outro arco
        assertThat(material).doesNotContain("Segredo só meu");                // privada nunca vai ao modelo
    }

    @Test
    void pelaPaginaDaCampanhaOCronistaUsaOArcoDaSessaoMaisRecenteComAnotacoes() throws Exception {
        respostaCompleta(pergunta("/api/campanhas/" + campanhaId + "/assistente", aventureiro));

        PedidoAoModelo pedido = modelo.pedidos.getFirst();
        assertThat(pedido.instrucoes()).doesNotContain("página da sessão");
        assertThat(material(pedido)).contains("O burgomestre deu uma festa").doesNotContain("Cruzamos a névoa");
    }

    @Test
    void quemEstaDeForaNaoUsaOCronista() throws Exception {
        mvc.perform(pergunta("/api/campanhas/" + campanhaId + "/assistente", deFora)).andExpect(status().isForbidden());
        mvc.perform(pergunta("/api/sessoes/" + sessaoVallaki + "/assistente", deFora)).andExpect(status().isForbidden());
    }
}
