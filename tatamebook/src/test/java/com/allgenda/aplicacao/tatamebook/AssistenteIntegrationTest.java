package com.allgenda.aplicacao.tatamebook;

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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// O parceiro de treino responde por SSE com o material da turma. O modelo de linguagem é falso: registra o pedido.
@Import(AssistenteIntegrationTest.Configuracao.class)
class AssistenteIntegrationTest extends IntegracaoTatamebook {

    static class ModeloFalso implements ModeloDeLinguagem {
        final List<PedidoAoModelo> pedidos = new ArrayList<>();

        @Override
        public boolean configurado() {
            return true;
        }

        @Override
        public void responder(PedidoAoModelo pedido, Consumer<String> aoReceberTexto) {
            pedidos.add(pedido);
            aoReceberTexto.accept("Bom treino, ");
            aoReceberTexto.accept("vamos revisar!");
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

    private String turmaId;
    private String treinoRecente;
    private String treinoAntigo;

    // dois treinos: um de 3 dias atrás e outro de 60 dias atrás, cada um com uma anotação do grupo
    private void criarTurmaComTreinos(String semanas) throws Exception {
        modelo.pedidos.clear();
        turmaId = criar("/api/turmas", "{\"nome\":\"Turma da noite\",\"modalidade\":\"JIU_JITSU\""
                + (semanas == null ? "" : ",\"semanasDoAssistente\":" + semanas) + "}", professor);
        colocarNaTurma(turmaId, aluno);
        treinoAntigo = criar("/api/treinos", "{\"turmaId\":\"" + turmaId + "\",\"data\":\"" + LocalDate.now().minusDays(60)
                + "\",\"horario\":\"19:00\",\"tema\":\"Armlock\",\"tipo\":\"TECNICA\"}", professor);
        treinoRecente = criar("/api/treinos", "{\"turmaId\":\"" + turmaId + "\",\"data\":\"" + LocalDate.now().minusDays(3)
                + "\",\"horario\":\"19:00\",\"tema\":\"Raspagem de gancho\",\"tipo\":\"TECNICA\"}", professor);
        criar("/api/anotacoes", "{\"encontroId\":\"" + treinoAntigo + "\",\"conteudo\":\"Armlock da guarda fechada\"}", professor);
        criar("/api/anotacoes", "{\"encontroId\":\"" + treinoRecente + "\",\"conteudo\":\"Gancho por dentro da perna\"}", aluno);
        criar("/api/anotacoes", "{\"encontroId\":\"" + treinoRecente + "\",\"conteudo\":\"Meu joelho doeu\",\"visibilidade\":\"PRIVADA\"}", aluno);
    }

    private RequestBuilder pergunta(String caminho, Pessoa quem) {
        return comToken(post(caminho).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_PROBLEM_JSON)
                .content("{\"mensagens\":[{\"papel\":\"USUARIO\",\"texto\":\"Revise as técnicas\"}]}"), quem);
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
    void semSemanasNaTurmaOParceiroUsaTodoOMaterialMenosAsPrivadas() throws Exception {
        criarTurmaComTreinos(null);
        String corpo = respostaCompleta(pergunta("/api/turmas/" + turmaId + "/assistente", aluno));

        assertThat(corpo).containsSubsequence("event:texto", "Bom treino, ", "event:texto", "vamos revisar!", "event:fim");
        PedidoAoModelo pedido = modelo.pedidos.getFirst();
        assertThat(pedido.instrucoes()).contains("parceiro de treino", "Jiu-jitsu · Turma da noite", "profissional de saúde");
        assertThat(material(pedido)).contains("Armlock da guarda fechada", "Gancho por dentro da perna")
                .doesNotContain("Meu joelho doeu");                            // privada nunca vai ao modelo
    }

    @Test
    void comSemanasNaTurmaOParceiroSoVeOMaterialDaJanela() throws Exception {
        criarTurmaComTreinos("2");
        respostaCompleta(pergunta("/api/treinos/" + treinoRecente + "/assistente", professor));

        PedidoAoModelo pedido = modelo.pedidos.getFirst();
        assertThat(pedido.instrucoes()).contains("página do treino", "Técnica · Raspagem de gancho");
        assertThat(material(pedido)).contains("Gancho por dentro da perna").doesNotContain("Armlock da guarda fechada");
    }

    @Test
    void quemEstaDeForaNaoUsaOParceiro() throws Exception {
        criarTurmaComTreinos(null);
        mvc.perform(pergunta("/api/turmas/" + turmaId + "/assistente", deFora)).andExpect(status().isForbidden());
        mvc.perform(pergunta("/api/treinos/" + treinoRecente + "/assistente", deFora)).andExpect(status().isForbidden());
    }
}
