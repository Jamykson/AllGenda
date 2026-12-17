package com.allgenda.aplicacao.tatamebook;

import com.allgenda.aplicacao.tatamebook.model.EventoTatame;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// O EventoTatame é o Evento do TatameBook: tipo obrigatório e local opcional.
class EventoTatameIntegrationTest extends IntegracaoTatamebook {

    private String turmaId;

    @BeforeEach
    void criarTurmaComAluno() throws Exception {
        turmaId = criarTurma(professor);
        colocarNaTurma(turmaId, aluno);
    }

    private String corpo(String tipo, String local) {
        return "{\"turmaId\":\"" + turmaId + "\",\"descricao\":\"Exame de faixa de dezembro\",\"data\":\"2026-12-12\""
                + (tipo == null ? "" : ",\"tipo\":\"" + tipo + "\"")
                + (local == null ? "" : ",\"local\":\"" + local + "\"") + "}";
    }

    @Test
    void professorCriaEventoComESemLocal() throws Exception {
        mvc.perform(comToken(post("/api/eventos").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("EXAME_DE_GRADUACAO", " Academia central ")), professor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("EXAME_DE_GRADUACAO"))
                .andExpect(jsonPath("$.local").value("Academia central"))
                .andExpect(jsonPath("$.turmaNome").value("Turma da noite"));
        mvc.perform(comToken(post("/api/eventos").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("SEM_TREINO", null)), professor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.local").doesNotExist());
    }

    @Test
    void tipoObrigatorioEConhecido() throws Exception {
        mvc.perform(comToken(post("/api/eventos").contentType(MediaType.APPLICATION_JSON).content(corpo(null, null)), professor))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("O tipo do evento é obrigatório")));
        mvc.perform(comToken(post("/api/eventos").contentType(MediaType.APPLICATION_JSON).content(corpo("LUAU", null)), professor))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soOProfessorCriaEAlunosListam() throws Exception {
        mvc.perform(comToken(post("/api/eventos").contentType(MediaType.APPLICATION_JSON).content(corpo("CAMPEONATO", null)), aluno))
                .andExpect(status().isForbidden());
        criar("/api/eventos", corpo("SEMINARIO", null), professor);
        mvc.perform(comToken(get("/api/eventos").param("turmaId", turmaId), aluno))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].tipo").value("SEMINARIO"));
        mvc.perform(comToken(get("/api/eventos").param("turmaId", turmaId), deFora))
                .andExpect(status().isForbidden());
    }

    @Test
    void diasAteEventoContaDeHojeAteADataEFicaNegativoDepoisDela() {
        EventoTatame evento = new EventoTatame();
        evento.setData(LocalDate.of(2026, 12, 12));
        assertEquals(7, evento.diasAteEvento(LocalDate.of(2026, 12, 5)));
        assertEquals(0, evento.diasAteEvento(LocalDate.of(2026, 12, 12)));
        assertEquals(-2, evento.diasAteEvento(LocalDate.of(2026, 12, 14)));
    }
}
