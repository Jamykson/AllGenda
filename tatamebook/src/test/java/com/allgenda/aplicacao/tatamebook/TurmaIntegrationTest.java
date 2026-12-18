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

// A turma é o Grupo do TatameBook: modalidade obrigatória, nível e semanas do assistente opcionais, validados
// pelo gancho validarAplicacao(); o rótulo junta a modalidade e o nome.
class TurmaIntegrationTest extends IntegracaoTatamebook {

    private org.springframework.test.web.servlet.ResultActions criarComo(String json) throws Exception {
        return mvc.perform(comToken(post("/api/turmas").contentType(MediaType.APPLICATION_JSON).content(json), professor));
    }

    @Test
    void professorCriaATurmaEORotuloMostraAModalidade() throws Exception {
        criarComo("{\"nome\":\"Turma da noite\",\"descricao\":\"Seg e qua\",\"modalidade\":\"JIU_JITSU\",\"nivel\":\"INICIANTE\",\"semanasPadraoDoAssistente\":4}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Turma da noite"))
                .andExpect(jsonPath("$.modalidade").value("JIU_JITSU"))
                .andExpect(jsonPath("$.nivel").value("INICIANTE"))
                .andExpect(jsonPath("$.semanasPadraoDoAssistente").value(4))
                .andExpect(jsonPath("$.rotulo").value("Jiu-jitsu · Turma da noite"));
    }

    @Test
    void nivelESemanasSaoOpcionais() throws Exception {
        criarComo("{\"nome\":\"Judô kids\",\"modalidade\":\"JUDO\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nivel").doesNotExist())
                .andExpect(jsonPath("$.semanasPadraoDoAssistente").doesNotExist())
                .andExpect(jsonPath("$.rotulo").value("Judô · Judô kids"));
    }

    @Test
    void modalidadeObrigatoriaESemanasEntre1e52() throws Exception {
        criarComo("{\"nome\":\"Sem modalidade\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("A modalidade da turma é obrigatória")));
        criarComo("{\"nome\":\"Zero\",\"modalidade\":\"KARATE\",\"semanasPadraoDoAssistente\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("As semanas do assistente devem estar entre 1 e 52."));
        criarComo("{\"nome\":\"Muitas\",\"modalidade\":\"KARATE\",\"semanasPadraoDoAssistente\":53}").andExpect(status().isBadRequest());
        criarComo("{\"nome\":\"Esgrima\",\"modalidade\":\"ESGRIMA\"}").andExpect(status().isBadRequest());
    }

    @Test
    void cadaPessoaVeSoAsTurmasEmQueEsta() throws Exception {
        String turmaId = criarTurma(professor);
        colocarNaTurma(turmaId, aluno);

        mvc.perform(comToken(get("/api/turmas"), professor)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(turmaId));
        mvc.perform(comToken(get("/api/turmas"), aluno)).andExpect(jsonPath("$[0].id").value(turmaId));
        mvc.perform(comToken(get("/api/turmas"), deFora)).andExpect(jsonPath("$").value(empty()));
        mvc.perform(comToken(get("/api/turmas/{id}", turmaId), deFora)).andExpect(status().isForbidden());
    }

    @Test
    void soOProfessorEditaESubstituiOsCamposDaTurma() throws Exception {
        String turmaId = criar("/api/turmas", "{\"nome\":\"Turma da noite\",\"modalidade\":\"JIU_JITSU\",\"nivel\":\"AVANCADO\",\"semanasPadraoDoAssistente\":8}", professor);
        colocarNaTurma(turmaId, aluno);
        String corpo = "{\"descricao\":\"Nova descrição\",\"modalidade\":\"MUAY_THAI\",\"nivel\":\"INTERMEDIARIO\",\"semanasPadraoDoAssistente\":2}";

        mvc.perform(comToken(patch("/api/turmas/{id}", turmaId).contentType(MediaType.APPLICATION_JSON).content(corpo), aluno))
                .andExpect(status().isForbidden());

        mvc.perform(comToken(patch("/api/turmas/{id}", turmaId).contentType(MediaType.APPLICATION_JSON).content(corpo), professor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modalidade").value("MUAY_THAI"))
                .andExpect(jsonPath("$.nivel").value("INTERMEDIARIO"))
                .andExpect(jsonPath("$.semanasPadraoDoAssistente").value(2))
                .andExpect(jsonPath("$.descricao").value("Nova descrição"))
                .andExpect(jsonPath("$.rotulo").value("Muay thai · Turma da noite")); // o nome não muda por aqui

        // o PATCH substitui todos os campos: o que não vem (ou vem vazio, como o front manda) fica vazio
        mvc.perform(comToken(patch("/api/turmas/{id}", turmaId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modalidade\":\"MUAY_THAI\",\"semanasPadraoDoAssistente\":\"\"}"), professor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").doesNotExist())
                .andExpect(jsonPath("$.semanasPadraoDoAssistente").doesNotExist())
                .andExpect(jsonPath("$.descricao").doesNotExist());

        // sem a modalidade, é 400 e nada muda
        mvc.perform(comToken(patch("/api/turmas/{id}", turmaId).contentType(MediaType.APPLICATION_JSON).content("{}"), professor))
                .andExpect(status().isBadRequest());
        mvc.perform(comToken(get("/api/turmas/{id}", turmaId), professor)).andExpect(jsonPath("$.modalidade").value("MUAY_THAI"));
    }

    @Test
    void soOProfessorExcluiATurma() throws Exception {
        String turmaId = criarTurma(professor);
        colocarNaTurma(turmaId, aluno);

        mvc.perform(comToken(delete("/api/turmas/{id}", turmaId), aluno)).andExpect(status().isForbidden());
        mvc.perform(comToken(delete("/api/turmas/{id}", turmaId), professor)).andExpect(status().isNoContent());
        mvc.perform(comToken(get("/api/turmas"), professor)).andExpect(jsonPath("$").value(empty()));
    }

    @Test
    void semTokenAApiRecusa() throws Exception {
        mvc.perform(get("/api/turmas")).andExpect(status().isUnauthorized());
    }
}
