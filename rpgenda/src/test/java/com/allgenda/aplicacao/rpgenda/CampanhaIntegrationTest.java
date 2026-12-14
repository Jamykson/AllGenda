package com.allgenda.aplicacao.rpgenda;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A campanha é o Grupo do RPGenda: sistema e tema obrigatórios, validados pelo gancho validarAplicacao().
class CampanhaIntegrationTest extends IntegracaoRpgenda {

    private String criarComo(String json) throws Exception {
        return mvc.perform(comToken(post("/api/campanhas").contentType(MediaType.APPLICATION_JSON).content(json), mestre))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void mestreCriaACampanhaComSistemaETema() throws Exception {
        mvc.perform(comToken(post("/api/campanhas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"A Maldição de Strahd\",\"descricao\":\"Barovia\",\"sistema\":\"  D&D 5e \",\"tema\":\"Terror gótico\"}"), mestre))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("A Maldição de Strahd"))
                .andExpect(jsonPath("$.sistema").value("D&D 5e"))
                .andExpect(jsonPath("$.tema").value("Terror gótico"))
                .andExpect(jsonPath("$.rotulo").value("A Maldição de Strahd"));
    }

    @Test
    void sistemaETemaSaoObrigatorios() throws Exception {
        mvc.perform(comToken(post("/api/campanhas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem sistema\",\"tema\":\"Fantasia\"}"), mestre))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O sistema da campanha é obrigatório."));
        mvc.perform(comToken(post("/api/campanhas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sem tema\",\"sistema\":\"D&D 5e\",\"tema\":\"  \"}"), mestre))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O tema da campanha é obrigatório."));
        mvc.perform(comToken(post("/api/campanhas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Grande\",\"sistema\":\"" + "x".repeat(101) + "\",\"tema\":\"Fantasia\"}"), mestre))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cadaPessoaVeSoAsCampanhasDaSuaMesa() throws Exception {
        String campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);

        mvc.perform(comToken(get("/api/campanhas"), mestre)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(campanhaId));
        mvc.perform(comToken(get("/api/campanhas"), aventureiro)).andExpect(jsonPath("$[0].id").value(campanhaId));
        mvc.perform(comToken(get("/api/campanhas"), deFora)).andExpect(jsonPath("$").value(empty()));
        mvc.perform(comToken(get("/api/campanhas/{id}", campanhaId), deFora)).andExpect(status().isForbidden());
    }

    @Test
    void soOMestreEditaESubstituiOsCamposDaCampanha() throws Exception {
        String campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);
        String corpo = "{\"descricao\":\"Nova descrição\",\"sistema\":\"Tormenta20\",\"tema\":\"Fantasia heroica\"}";

        mvc.perform(comToken(patch("/api/campanhas/{id}", campanhaId).contentType(MediaType.APPLICATION_JSON).content(corpo), aventureiro))
                .andExpect(status().isForbidden());

        mvc.perform(comToken(patch("/api/campanhas/{id}", campanhaId).contentType(MediaType.APPLICATION_JSON).content(corpo), mestre))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sistema").value("Tormenta20"))
                .andExpect(jsonPath("$.tema").value("Fantasia heroica"))
                .andExpect(jsonPath("$.descricao").value("Nova descrição"))
                .andExpect(jsonPath("$.nome").value("A Maldição de Strahd")); // o nome não muda por aqui

        // o PATCH substitui todos os campos: faltando um obrigatório, é 400 e nada muda
        mvc.perform(comToken(patch("/api/campanhas/{id}", campanhaId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sistema\":\"Tormenta20\"}"), mestre))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O tema da campanha é obrigatório."));
        mvc.perform(comToken(get("/api/campanhas/{id}", campanhaId), mestre)).andExpect(jsonPath("$.tema").value("Fantasia heroica"));
    }

    @Test
    void soOMestreExcluiACampanha() throws Exception {
        String campanhaId = criarCampanha(mestre);
        colocarNaMesa(campanhaId, aventureiro);

        mvc.perform(comToken(delete("/api/campanhas/{id}", campanhaId), aventureiro)).andExpect(status().isForbidden());
        mvc.perform(comToken(delete("/api/campanhas/{id}", campanhaId), mestre)).andExpect(status().isNoContent());
        mvc.perform(comToken(get("/api/campanhas"), mestre)).andExpect(jsonPath("$").value(empty()));
    }

    @Test
    void semTokenAApiRecusa() throws Exception {
        mvc.perform(get("/api/campanhas")).andExpect(status().isUnauthorized());
    }
}
