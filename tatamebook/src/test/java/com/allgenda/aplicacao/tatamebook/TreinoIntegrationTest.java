package com.allgenda.aplicacao.tatamebook;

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

// O treino é o Encontro do TatameBook: tema, tipo e local opcionais; sem tema, o treino se chama "Treino";
// resumo "Sparring · tema" ou só o tema.
class TreinoIntegrationTest extends IntegracaoTatamebook {

    private String turmaId;

    @BeforeEach
    void criarTurmaComAluno() throws Exception {
        turmaId = criarTurma(professor);
        colocarNaTurma(turmaId, aluno);
    }

    private String corpo(String extras) {
        return "{\"turmaId\":\"" + turmaId + "\",\"data\":\"2026-10-19\",\"horario\":\"19:00\"" + extras + "}";
    }

    private String treinoId() throws Exception {
        return criar("/api/treinos", corpo(",\"tema\":\"Passagem de guarda\",\"tipo\":\"TECNICA\",\"local\":\"Tatame 2\""), professor);
    }

    @Test
    void professorCriaTreinoComTemaTipoELocal() throws Exception {
        mvc.perform(comToken(post("/api/treinos").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(",\"tema\":\"  Passagem de guarda \",\"tipo\":\"SPARRING\",\"local\":\" Tatame 2 \"")), professor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tema").value("Passagem de guarda"))
                .andExpect(jsonPath("$.tipo").value("SPARRING"))
                .andExpect(jsonPath("$.local").value("Tatame 2"))
                .andExpect(jsonPath("$.resumo").value("Sparring · Passagem de guarda"))
                .andExpect(jsonPath("$.turmaNome").value("Turma da noite"))
                .andExpect(jsonPath("$.cancelada").value(false))
                .andExpect(jsonPath("$.anotacoes").value(0));
    }

    @Test
    void semTemaOTreinoSeChamaTreinoETipoELocalSaoOpcionais() throws Exception {
        mvc.perform(comToken(post("/api/treinos").contentType(MediaType.APPLICATION_JSON).content(corpo(",\"tema\":\"   \"")), professor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tema").value("Treino"))
                .andExpect(jsonPath("$.tipo").doesNotExist())
                .andExpect(jsonPath("$.local").doesNotExist())
                .andExpect(jsonPath("$.resumo").value("Treino"));
        mvc.perform(comToken(post("/api/treinos").contentType(MediaType.APPLICATION_JSON).content(corpo("")), professor))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tema").value("Treino"));
        mvc.perform(comToken(post("/api/treinos").contentType(MediaType.APPLICATION_JSON).content(corpo(",\"tipo\":\"YOGA\"")), professor))
                .andExpect(status().isBadRequest());
        mvc.perform(comToken(post("/api/treinos").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(",\"tema\":\"" + "x".repeat(151) + "\"")), professor))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soOProfessorCriaEAlunosLeem() throws Exception {
        String id = treinoId();
        mvc.perform(comToken(post("/api/treinos").contentType(MediaType.APPLICATION_JSON).content(corpo("")), aluno))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(get("/api/treinos").param("turmaId", turmaId), aluno))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(comToken(get("/api/treinos/{id}", id), aluno)).andExpect(status().isOk());
        mvc.perform(comToken(get("/api/treinos/{id}", id), deFora)).andExpect(status().isForbidden());
    }

    @Test
    void edicaoParcialTemaEmBrancoEOCancelamento() throws Exception {
        String id = treinoId();
        mvc.perform(comToken(patch("/api/treinos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SPARRING\"}"), aluno))
                .andExpect(status().isForbidden());

        mvc.perform(comToken(patch("/api/treinos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SPARRING\"}"), professor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("SPARRING"))
                .andExpect(jsonPath("$.tema").value("Passagem de guarda"))    // o que não veio não muda
                .andExpect(jsonPath("$.local").value("Tatame 2"))
                .andExpect(jsonPath("$.resumo").value("Sparring · Passagem de guarda"));

        // tema em branco volta ao padrão; local em branco limpa
        mvc.perform(comToken(patch("/api/treinos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tema\":\" \",\"local\":\"\"}"), professor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tema").value("Treino"))
                .andExpect(jsonPath("$.local").doesNotExist());

        mvc.perform(comToken(patch("/api/treinos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cancelada\":true}"), professor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cancelada").value(true));
    }

    @Test
    void soOProfessorExclui() throws Exception {
        String id = treinoId();
        mvc.perform(comToken(delete("/api/treinos/{id}", id), aluno)).andExpect(status().isForbidden());
        mvc.perform(comToken(delete("/api/treinos/{id}", id), professor)).andExpect(status().isNoContent());
        mvc.perform(comToken(get("/api/treinos").param("turmaId", turmaId), professor)).andExpect(jsonPath("$").value(empty()));
    }
}
