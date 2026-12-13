package com.allgenda.aplicacao.rpgenda;

import com.allgenda.framework.dto.request.LoginRequestDTO;
import com.allgenda.framework.dto.request.UsuarioRequestDTO;
import com.allgenda.framework.service.AuthService;
import com.allgenda.framework.service.UsuarioService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Base dos testes de integração do RPGenda: o MockMvc com a segurança ligada, três pessoas (o mestre, um
// aventureiro que já está na mesa e uma pessoa de fora) e atalhos para criar coisas pela API, como o front faz.
@SpringBootTest
abstract class IntegracaoRpgenda {

    protected record Pessoa(String email, String token) {}

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filtros;
    @Autowired UsuarioService cadastroUsuarios;
    @Autowired AuthService auth;

    protected MockMvc mvc;
    protected Pessoa mestre;
    protected Pessoa aventureiro;
    protected Pessoa deFora;

    @BeforeEach
    void prepararPessoas() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filtros).build();
        mestre = criarPessoa("Mestre");
        aventureiro = criarPessoa("Aventureiro");
        deFora = criarPessoa("Visitante");
    }

    protected Pessoa criarPessoa(String prefixo) {
        String sufixo = UUID.randomUUID().toString();
        String email = prefixo.toLowerCase() + "-" + sufixo + "@example.com";
        cadastroUsuarios.cadastrar(new UsuarioRequestDTO(prefixo + " " + sufixo, email, "senha-forte-123"));
        return new Pessoa(email, auth.login(new LoginRequestDTO(email, "senha-forte-123")).token());
    }

    protected static RequestBuilder comToken(AbstractMockHttpServletRequestBuilder<?> requisicao, Pessoa quem) {
        return requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + quem.token());
    }

    // POST que deve dar 201; devolve o id do que foi criado
    protected String criar(String caminho, String json, Pessoa quem) throws Exception {
        String resposta = mvc.perform(comToken(post(caminho).contentType(MediaType.APPLICATION_JSON).content(json), quem))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }

    protected String criarCampanha(Pessoa dono) throws Exception {
        return criar("/api/campanhas",
                "{\"nome\":\"A Maldição de Strahd\",\"sistema\":\"D&D 5e\",\"tema\":\"Terror gótico\"}", dono);
    }

    // o mestre convida e o aventureiro aceita: ele passa a participar da campanha
    protected void colocarNaMesa(String campanhaId, Pessoa convidado) throws Exception {
        String conviteId = criar("/api/grupos/" + campanhaId + "/convites", "{\"email\":\"" + convidado.email() + "\"}", mestre);
        mvc.perform(comToken(patch("/api/convites/{id}/aceitar", conviteId), convidado)).andExpect(status().isOk());
    }
}
