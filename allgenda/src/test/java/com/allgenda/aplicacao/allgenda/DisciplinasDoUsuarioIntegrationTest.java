package com.allgenda.aplicacao.allgenda;

import com.allgenda.framework.dto.request.LoginRequestDTO;
import com.allgenda.framework.dto.request.UsuarioRequestDTO;
import com.allgenda.framework.service.AuthService;
import com.allgenda.framework.service.UsuarioService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Sem @Transactional, como os outros testes de integração: cada requisição confirma a própria transação.
@SpringBootTest
class DisciplinasDoUsuarioIntegrationTest {

    private record Pessoa(String email, String token) {}

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filtros;
    @Autowired UsuarioService cadastroUsuarios;
    @Autowired AuthService auth;

    private MockMvc mvc;
    private Pessoa dono;
    private Pessoa convidado;
    private String disciplinaId;

    @BeforeEach
    void setUp() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filtros).build();
        dono = criarPessoa("Dono");
        convidado = criarPessoa("Convidado");
        disciplinaId = criar("/api/disciplinas", "{\"nome\":\"PDS\",\"codigo\":\"DIM0138\",\"professor\":\"Profa. Ana\",\"semestre\":\"2026.2\"}", dono);
    }

    private Pessoa criarPessoa(String prefixo) {
        String sufixo = UUID.randomUUID().toString();
        String email = prefixo.toLowerCase() + "-" + sufixo + "@example.com";
        cadastroUsuarios.cadastrar(new UsuarioRequestDTO(prefixo + " " + sufixo, email, "senha-forte-123"));
        return new Pessoa(email, auth.login(new LoginRequestDTO(email, "senha-forte-123")).token());
    }

    private RequestBuilder comToken(AbstractMockHttpServletRequestBuilder<?> requisicao, Pessoa quem) {
        return requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + quem.token());
    }

    private String criar(String caminho, String json, Pessoa quem) throws Exception {
        String resposta = mvc.perform(comToken(post(caminho)
                        .contentType(MediaType.APPLICATION_JSON).content(json), quem))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }

    private String convidar() throws Exception {
        return criar("/api/disciplinas/" + disciplinaId + "/convites",
                "{\"email\":\"" + convidado.email() + "\"}", dono);
    }

    @Test
    void donoVeASuaDisciplina() throws Exception {
        mvc.perform(comToken(get("/api/disciplinas"), dono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(disciplinaId)));
    }

    @Test
    void quemNaoParticipaNaoVeADisciplina() throws Exception {
        mvc.perform(comToken(get("/api/disciplinas"), convidado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void convitePendenteOuRecusadoNaoMostraADisciplina() throws Exception {
        String conviteId = convidar();   // pendente
        mvc.perform(comToken(get("/api/disciplinas"), convidado))
                .andExpect(jsonPath("$", empty()));

        mvc.perform(comToken(patch("/api/convites/{id}/recusar", conviteId), convidado)).andExpect(status().isOk());
        mvc.perform(comToken(get("/api/disciplinas"), convidado))
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void aposAceitarOConviteADisciplinaAparece() throws Exception {
        String conviteId = convidar();
        mvc.perform(comToken(patch("/api/convites/{id}/aceitar", conviteId), convidado)).andExpect(status().isOk());

        mvc.perform(comToken(get("/api/disciplinas"), convidado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(disciplinaId)));
    }

    // Regressão: a lista carrega a disciplina pela participação (associação preguiçosa), e os atributos próprios da
    // Disciplina não podem sumir nesse caminho. Aqui não há transação de teste, então é o caminho real.
    @Test
    void listaEBuscaDevolvemOsAtributosDaDisciplinaDepoisDeGravados() throws Exception {
        mvc.perform(comToken(get("/api/disciplinas"), dono))
                .andExpect(jsonPath("$[0].codigo").value("DIM0138"))
                .andExpect(jsonPath("$[0].professor").value("Profa. Ana"))
                .andExpect(jsonPath("$[0].semestre").value("2026.2"))
                .andExpect(jsonPath("$[0].rotulo").value("DIM0138 · PDS"));
        mvc.perform(comToken(get("/api/disciplinas/{id}", disciplinaId), dono))
                .andExpect(jsonPath("$.codigo").value("DIM0138"))
                .andExpect(jsonPath("$.professor").value("Profa. Ana"));
    }

    @Test
    void editarPeloDonoMantemOsAtributosNaListaEOPatchEncontraADisciplina() throws Exception {
        mvc.perform(comToken(patch("/api/disciplinas/{id}", disciplinaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Nova\",\"codigo\":\"DIM0999\",\"professor\":\"Prof. Beto\",\"semestre\":\"2027.1\"}"), dono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("DIM0999"));
        mvc.perform(comToken(get("/api/disciplinas"), dono))
                .andExpect(jsonPath("$[0].codigo").value("DIM0999"))
                .andExpect(jsonPath("$[0].professor").value("Prof. Beto"))
                .andExpect(jsonPath("$[0].semestre").value("2027.1"))
                .andExpect(jsonPath("$[0].descricao").value("Nova"));
    }
}
