package com.allgenda.aplicacao.rpgenda;

import com.allgenda.aplicacao.rpgenda.model.SessaoEspecial;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A sessão especial é o Evento do RPGenda: tipo obrigatório e duração estimada opcional (1 a 24 horas).
class SessaoEspecialIntegrationTest extends IntegracaoRpgenda {

    private String campanhaId;

    @BeforeEach
    void criarMesa() throws Exception {
        campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);
    }

    private String corpo(String tipo, String duracao) {
        return "{\"campanhaId\":\"" + campanhaId + "\",\"descricao\":\"Duelo com Strahd\",\"data\":\"2026-11-07\""
                + (tipo == null ? "" : ",\"tipo\":\"" + tipo + "\"")
                + (duracao == null ? "" : ",\"duracaoEstimadaHoras\":" + duracao) + "}";
    }

    @Test
    void mestreCriaSessaoEspecialComESemDuracao() throws Exception {
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("LUTA_COM_BOSS", "6")), mestre))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("LUTA_COM_BOSS"))
                .andExpect(jsonPath("$.duracaoEstimadaHoras").value(6))
                .andExpect(jsonPath("$.campanhaNome").value("A Maldição de Strahd"));
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("FINAL_DE_ARCO", null)), mestre))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duracaoEstimadaHoras").doesNotExist());
    }

    @Test
    void tipoObrigatorioEDuracaoEntre1e24() throws Exception {
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON).content(corpo(null, "3")), mestre))
                .andExpect(status().isBadRequest());
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON).content(corpo("ONE_SHOT", "0")), mestre))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A duração estimada deve estar entre 1 e 24 horas."));
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON).content(corpo("ONE_SHOT", "25")), mestre))
                .andExpect(status().isBadRequest());
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON).content(corpo("MUITO_ESPECIAL", "3")), mestre))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soOMestreCriaEParticipantesListam() throws Exception {
        mvc.perform(comToken(post("/api/sessoes-especiais").contentType(MediaType.APPLICATION_JSON).content(corpo("ONE_SHOT", "4")), aventureiro))
                .andExpect(status().isForbidden());
        criar("/api/sessoes-especiais", corpo("SESSAO_ZERO", null), mestre);
        mvc.perform(comToken(get("/api/sessoes-especiais").param("campanhaId", campanhaId), aventureiro))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].tipo").value("SESSAO_ZERO"));
        mvc.perform(comToken(get("/api/sessoes-especiais").param("campanhaId", campanhaId), deFora))
                .andExpect(status().isForbidden());
    }

    @Test
    void diasAteSessaoContaDeHojeAteADataEFicaNegativoDepoisDela() {
        SessaoEspecial sessao = new SessaoEspecial();
        sessao.setData(LocalDate.of(2026, 11, 7));
        assertEquals(7, sessao.diasAteSessao(LocalDate.of(2026, 10, 31)));
        assertEquals(0, sessao.diasAteSessao(LocalDate.of(2026, 11, 7)));
        assertEquals(-2, sessao.diasAteSessao(LocalDate.of(2026, 11, 9)));
    }
}
