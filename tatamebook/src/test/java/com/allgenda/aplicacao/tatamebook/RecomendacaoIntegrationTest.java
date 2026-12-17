package com.allgenda.aplicacao.tatamebook;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A rota das recomendações da turma: o acesso e a ligação com o RecomendadorTatameBook (as regras têm teste próprio).
class RecomendacaoIntegrationTest extends IntegracaoTatamebook {

    @Test
    void participanteRecebeAsRecomendacoesEQuemEstaDeForaNao() throws Exception {
        String turmaId = criarTurma(professor);
        colocarNaTurma(turmaId, aluno);
        // um treino de hoje que o aluno ainda não anotou: a regra "anotar o treino" aparece
        String hoje = LocalDate.now().toString();
        String treinoId = criar("/api/treinos", "{\"turmaId\":\"" + turmaId + "\",\"data\":\"" + hoje
                + "\",\"horario\":\"19:00\",\"tema\":\"Raspagem\"}", professor);

        mvc.perform(comToken(get("/api/turmas/{id}/recomendacoes", turmaId), aluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acao").value("NENHUMA"))
                .andExpect(jsonPath("$[0].encontroId").value(treinoId));
        mvc.perform(comToken(get("/api/turmas/{id}/recomendacoes", turmaId).param("treinoId", treinoId), professor))
                .andExpect(status().isOk());
        mvc.perform(comToken(get("/api/turmas/{id}/recomendacoes", turmaId), deFora))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/turmas/{id}/recomendacoes", turmaId)).andExpect(status().isUnauthorized());
    }
}
