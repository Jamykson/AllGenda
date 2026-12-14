package com.allgenda.aplicacao.rpgenda;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A sessão é o Encontro do RPGenda: título, modalidade e arco obrigatórios; resumo "título · arco".
class SessaoIntegrationTest extends IntegracaoRpgenda {

    private String campanhaId;

    @BeforeEach
    void criarMesa() throws Exception {
        campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);
    }

    private String corpo(String titulo, String modalidade, String arco) {
        return "{\"campanhaId\":\"" + campanhaId + "\",\"data\":\"2026-10-19\",\"horario\":\"19:00\""
                + (titulo == null ? "" : ",\"titulo\":\"" + titulo + "\"")
                + (modalidade == null ? "" : ",\"modalidade\":\"" + modalidade + "\"")
                + (arco == null ? "" : ",\"arco\":\"" + arco + "\"") + "}";
    }

    private String sessaoId() throws Exception {
        return criar("/api/sessoes", corpo("O Castelo Ravenloft", "PRESENCIAL", "Barovia"), mestre);
    }

    @Test
    void mestreCriaSessaoEORotuloMostraTituloEArco() throws Exception {
        mvc.perform(comToken(post("/api/sessoes").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("  O Castelo Ravenloft ", "PRESENCIAL", " Barovia")), mestre))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("O Castelo Ravenloft"))
                .andExpect(jsonPath("$.arco").value("Barovia"))
                .andExpect(jsonPath("$.modalidade").value("PRESENCIAL"))
                .andExpect(jsonPath("$.resumo").value("O Castelo Ravenloft · Barovia"))
                .andExpect(jsonPath("$.campanhaNome").value("A Maldição de Strahd"))
                .andExpect(jsonPath("$.cancelada").value(false))
                .andExpect(jsonPath("$.anotacoes").value(0));
    }

    @Test
    void tituloModalidadeEArcoSaoObrigatorios() throws Exception {
        mvc.perform(comToken(post("/api/sessoes").contentType(MediaType.APPLICATION_JSON).content(corpo(null, "ONLINE", "Barovia")), mestre))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("O título da sessão é obrigatório."));
        mvc.perform(comToken(post("/api/sessoes").contentType(MediaType.APPLICATION_JSON).content(corpo("Chegada", null, "Barovia")), mestre))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("A modalidade da sessão é obrigatória: PRESENCIAL ou ONLINE."));
        mvc.perform(comToken(post("/api/sessoes").contentType(MediaType.APPLICATION_JSON).content(corpo("Chegada", "ONLINE", "  ")), mestre))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("O arco da sessão é obrigatório."));
        mvc.perform(comToken(post("/api/sessoes").contentType(MediaType.APPLICATION_JSON).content(corpo("Chegada", "HIBRIDA", "Barovia")), mestre))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soOMestreCriaEParticipantesLeem() throws Exception {
        String id = sessaoId();
        mvc.perform(comToken(post("/api/sessoes").contentType(MediaType.APPLICATION_JSON).content(corpo("Outra", "ONLINE", "Barovia")), aventureiro))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(get("/api/sessoes").param("campanhaId", campanhaId), aventureiro))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(comToken(get("/api/sessoes/{id}", id), aventureiro)).andExpect(status().isOk());
        mvc.perform(comToken(get("/api/sessoes/{id}", id), deFora)).andExpect(status().isForbidden());
    }

    @Test
    void edicaoParcialEOCancelamento() throws Exception {
        String id = sessaoId();
        mvc.perform(comToken(patch("/api/sessoes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"arco\":\" Vallaki \",\"modalidade\":\"ONLINE\"}"), aventureiro))
                .andExpect(status().isForbidden());

        mvc.perform(comToken(patch("/api/sessoes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"arco\":\" Vallaki \",\"modalidade\":\"ONLINE\"}"), mestre))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arco").value("Vallaki"))
                .andExpect(jsonPath("$.modalidade").value("ONLINE"))
                .andExpect(jsonPath("$.titulo").value("O Castelo Ravenloft"))   // o que não veio não muda
                .andExpect(jsonPath("$.data").value("2026-10-19"))
                .andExpect(jsonPath("$.resumo").value("O Castelo Ravenloft · Vallaki"));

        mvc.perform(comToken(patch("/api/sessoes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelada\":true}"), mestre))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cancelada").value(true));

        // título e arco são obrigatórios: em branco é 400 e nada muda
        mvc.perform(comToken(patch("/api/sessoes/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"   \"}"), mestre))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("O título da sessão é obrigatório."));
        mvc.perform(comToken(get("/api/sessoes/{id}", id), mestre)).andExpect(jsonPath("$.titulo").value("O Castelo Ravenloft"));
    }

    @Test
    void soOMestreExclui() throws Exception {
        String id = sessaoId();
        mvc.perform(comToken(delete("/api/sessoes/{id}", id), aventureiro)).andExpect(status().isForbidden());
        mvc.perform(comToken(delete("/api/sessoes/{id}", id), mestre)).andExpect(status().isNoContent());
        mvc.perform(comToken(get("/api/sessoes").param("campanhaId", campanhaId), mestre)).andExpect(jsonPath("$").value(empty()));
    }
}
