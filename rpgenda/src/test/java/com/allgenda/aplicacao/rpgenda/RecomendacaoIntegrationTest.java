package com.allgenda.aplicacao.rpgenda;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A rota das recomendações da campanha: o acesso e a ligação com o RecomendadorMesaRpg (as regras têm teste próprio).
class RecomendacaoIntegrationTest extends IntegracaoRpgenda {

    @Test
    void participanteRecebeAsRecomendacoesEQuemEstaDeForaNao() throws Exception {
        String campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);
        // uma sessão de hoje que o aventureiro ainda não anotou: a regra "lembrar de anotar" aparece
        String hoje = LocalDate.now().toString();
        String sessaoId = criar("/api/sessoes", "{\"campanhaId\":\"" + campanhaId + "\",\"data\":\"" + hoje
                + "\",\"horario\":\"19:00\",\"titulo\":\"Chegada\",\"modalidade\":\"ONLINE\",\"arco\":\"Barovia\"}", mestre);

        mvc.perform(comToken(get("/api/campanhas/{id}/recomendacoes", campanhaId), aventureiro))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acao").value("NENHUMA"))
                .andExpect(jsonPath("$[0].encontroId").value(sessaoId));
        mvc.perform(comToken(get("/api/campanhas/{id}/recomendacoes", campanhaId).param("sessaoId", sessaoId), mestre))
                .andExpect(status().isOk());
        mvc.perform(comToken(get("/api/campanhas/{id}/recomendacoes", campanhaId), deFora))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/campanhas/{id}/recomendacoes", campanhaId)).andExpect(status().isUnauthorized());
    }
}
