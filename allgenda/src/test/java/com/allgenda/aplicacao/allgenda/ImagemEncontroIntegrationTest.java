package com.allgenda.aplicacao.allgenda;

import com.allgenda.framework.model.PapelParticipacao;
import com.allgenda.framework.dto.request.LoginRequestDTO;
import com.allgenda.framework.dto.request.UsuarioRequestDTO;
import com.allgenda.framework.dto.response.UsuarioResponseDTO;
import com.allgenda.aplicacao.allgenda.model.Aula;
import com.allgenda.aplicacao.allgenda.model.Disciplina;

import com.allgenda.framework.model.Participacao;
import com.allgenda.framework.model.StatusParticipacao;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.repository.ParticipacaoRepository;
import com.allgenda.framework.repository.UsuarioRepository;
import com.allgenda.framework.service.ArmazenamentoService;
import com.allgenda.framework.service.AuthService;
import com.allgenda.framework.service.UsuarioService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Sem @Transactional: cada requisição confirma a própria transação, como em produção,
// o que é necessário para o arquivo ser apagado do disco depois do commit da remoção.
@SpringBootTest
class ImagemEncontroIntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filtros;
    @Autowired AuthService auth;
    @Autowired UsuarioService cadastroUsuarios;
    @Autowired UsuarioRepository usuarios;
    @Autowired GrupoRepository disciplinas;
    @Autowired ParticipacaoRepository participacoes;
    @Autowired EncontroRepository aulas;
    @Autowired ImagemEncontroRepository imagens;
    @Autowired ArmazenamentoService armazenamento;

    private MockMvc mvc;
    private String tokenAutor;
    private String tokenColega;
    private String tokenDeFora;
    private UUID autorId;
    private UUID aulaId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(filtros).build();

        String sufixo = UUID.randomUUID().toString();
        var autor = cadastrar("Autor", sufixo);
        var colega = cadastrar("Colega", sufixo);
        var deFora = cadastrar("Visitante", sufixo);
        autorId = autor.id();
        tokenAutor = auth.login(new LoginRequestDTO(autor.email(), "senha-forte-123")).token();
        tokenColega = auth.login(new LoginRequestDTO(colega.email(), "senha-forte-123")).token();
        tokenDeFora = auth.login(new LoginRequestDTO(deFora.email(), "senha-forte-123")).token();

        var disciplina = new Disciplina();
        disciplina.setCodigo("DIM0138");
        disciplina.setProfessor("Profa. Ana");
        disciplina.setSemestre("2026.2");
        disciplina.setNome("PDS");
        disciplina = disciplinas.save(disciplina);
        participar(autor, disciplina, PapelParticipacao.DONO);
        participar(colega, disciplina, PapelParticipacao.MEMBRO);

        var aula = new Aula();
        aula.setGrupo(disciplina);
        aula.setData(LocalDate.now());
        aula.setHorario("08:00");
        aulaId = aulas.save(aula).getId();
    }

    private UsuarioResponseDTO cadastrar(String nome, String sufixo) {
        return cadastroUsuarios.cadastrar(new UsuarioRequestDTO(nome + " " + sufixo,
                nome.toLowerCase() + "-" + sufixo + "@example.com", "senha-forte-123"));
    }

    private void participar(UsuarioResponseDTO usuario, Disciplina disciplina, PapelParticipacao papel) {
        var participacao = new Participacao();
        participacao.setUsuario(usuarios.findById(usuario.id()).orElseThrow());
        participacao.setGrupo(disciplina);
        participacao.setPapel(papel);
        participacao.setStatus(StatusParticipacao.ACEITO);
        participacoes.save(participacao);
    }

    private static RequestBuilder comToken(AbstractMockHttpServletRequestBuilder<?> requisicao, String token) {
        return requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private MockMultipartHttpServletRequestBuilder envio(byte[] conteudo) {
        return multipart("/api/encontros/{id}/imagens", aulaId)
                .file(new MockMultipartFile("arquivo", "slide.png", "image/png", conteudo));
    }

    private RequestBuilder edicaoDaLegenda(String imagemId, String json, String token) {
        return comToken(patch("/api/encontros/{a}/imagens/{i}", aulaId, imagemId)
                .contentType(MediaType.APPLICATION_JSON).content(json), token);
    }

    private String enviarComoAutor() throws Exception {
        String resposta = mvc.perform(comToken(envio(PNG), tokenAutor))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }

    @Test
    void autorEnviaListaBaixaEditaLegendaERemoveImagem() throws Exception {
        String resposta = mvc.perform(comToken(envio(PNG).param("legenda", "  Diagrama de classes  "), tokenAutor))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString("/api/encontros/" + aulaId + "/imagens/")))
                .andExpect(jsonPath("$.legenda").value("Diagrama de classes"))
                .andExpect(jsonPath("$.nome").value("slide.png"))
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.tamanho").value(PNG.length))
                .andExpect(jsonPath("$.autorId").value(autorId.toString()))
                .andExpect(jsonPath("$.encontroId").value(aulaId.toString()))
                .andReturn().getResponse().getContentAsString();
        String imagemId = JsonPath.read(resposta, "$.id");
        String chave = imagens.findById(UUID.fromString(imagemId)).orElseThrow().getChaveArmazenamento();
        assertThat(armazenamento.carregar(chave)).isPresent();

        mvc.perform(comToken(get("/api/encontros/{id}/imagens", aulaId), tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(imagemId))
                .andExpect(jsonPath("$[0].url").value("/api/encontros/" + aulaId + "/imagens/" + imagemId));

        mvc.perform(comToken(get("/api/encontros/{a}/imagens/{i}", aulaId, imagemId), tokenAutor))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("inline")));

        mvc.perform(edicaoDaLegenda(imagemId, "{\"legenda\":\"Diagrama revisado\"}", tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legenda").value("Diagrama revisado"));
        mvc.perform(edicaoDaLegenda(imagemId, "{\"legenda\":\"\"}", tokenAutor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legenda").value(nullValue()));

        mvc.perform(comToken(delete("/api/encontros/{a}/imagens/{i}", aulaId, imagemId), tokenAutor))
                .andExpect(status().isNoContent());

        assertThat(imagens.existsById(UUID.fromString(imagemId))).isFalse();
        assertThat(armazenamento.carregar(chave)).isEmpty();
        mvc.perform(comToken(get("/api/encontros/{a}/imagens/{i}", aulaId, imagemId), tokenAutor))
                .andExpect(status().isNotFound());
    }

    @Test
    void imagemSemLegendaFicaComLegendaNula() throws Exception {
        mvc.perform(comToken(envio(PNG), tokenAutor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.legenda").value(nullValue()));
    }

    @Test
    void colegaParticipanteVeEBaixaMasNaoAlteraImagemDoAutor() throws Exception {
        String imagemId = enviarComoAutor();

        mvc.perform(comToken(get("/api/encontros/{id}/imagens", aulaId), tokenColega))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(imagemId));
        mvc.perform(comToken(get("/api/encontros/{a}/imagens/{i}", aulaId, imagemId), tokenColega))
                .andExpect(status().isOk());

        mvc.perform(edicaoDaLegenda(imagemId, "{\"legenda\":\"Do colega\"}", tokenColega))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Somente o autor da imagem pode alterá-la."));
        mvc.perform(comToken(delete("/api/encontros/{a}/imagens/{i}", aulaId, imagemId), tokenColega))
                .andExpect(status().isForbidden());

        assertThat(imagens.existsById(UUID.fromString(imagemId))).isTrue();
    }

    @Test
    void quemNaoParticipaNaoVeNemEnviaImagens() throws Exception {
        String imagemId = enviarComoAutor();

        mvc.perform(comToken(get("/api/encontros/{id}/imagens", aulaId), tokenDeFora))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(get("/api/encontros/{a}/imagens/{i}", aulaId, imagemId), tokenDeFora))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(envio(PNG), tokenDeFora))
                .andExpect(status().isForbidden());

        assertThat(imagens.findByEncontroIdOrderByPosicaoAscDataCriacaoAsc(aulaId)).hasSize(1);
    }

    private RequestBuilder reordenacao(String json, String token) {
        return comToken(put("/api/encontros/{id}/imagens/ordem", aulaId)
                .contentType(MediaType.APPLICATION_JSON).content(json), token);
    }

    @Test
    void imagensNovasEntramNoFimEUmParticipanteReordenaParaTodos() throws Exception {
        String primeira = enviarComoAutor();
        String segunda = enviarComoAutor();
        String terceira = enviarComoAutor();

        mvc.perform(comToken(get("/api/encontros/{id}/imagens", aulaId), tokenAutor))
                .andExpect(jsonPath("$[0].id").value(primeira))
                .andExpect(jsonPath("$[0].posicao").value(0))
                .andExpect(jsonPath("$[2].id").value(terceira))
                .andExpect(jsonPath("$[2].posicao").value(2));

        // o colega não é autor de nenhuma imagem, mas participa da disciplina
        mvc.perform(reordenacao("[\"" + terceira + "\",\"" + primeira + "\",\"" + segunda + "\"]", tokenColega))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(terceira))
                .andExpect(jsonPath("$[1].id").value(primeira))
                .andExpect(jsonPath("$[2].id").value(segunda));

        // a nova ordem vale para todos e as imagens enviadas depois continuam entrando no fim
        String quarta = enviarComoAutor();
        mvc.perform(comToken(get("/api/encontros/{id}/imagens", aulaId), tokenAutor))
                .andExpect(jsonPath("$[0].id").value(terceira))
                .andExpect(jsonPath("$[3].id").value(quarta));
    }

    @Test
    void ordemQueNaoListaExatamenteAsImagensDaAulaRecebe400() throws Exception {
        String primeira = enviarComoAutor();
        String segunda = enviarComoAutor();
        String mensagem = "A nova ordem deve listar exatamente as imagens do encontro.";

        mvc.perform(reordenacao("[\"" + primeira + "\"]", tokenAutor))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(mensagem));
        mvc.perform(reordenacao("[\"" + primeira + "\",\"" + primeira + "\"]", tokenAutor))
                .andExpect(status().isBadRequest());
        mvc.perform(reordenacao("[\"" + primeira + "\",\"" + UUID.randomUUID() + "\"]", tokenAutor))
                .andExpect(status().isBadRequest());

        mvc.perform(comToken(get("/api/encontros/{id}/imagens", aulaId), tokenAutor))
                .andExpect(jsonPath("$[0].id").value(primeira))
                .andExpect(jsonPath("$[1].id").value(segunda));
    }

    @Test
    void quemNaoParticipaNaoReordena() throws Exception {
        String imagemId = enviarComoAutor();

        mvc.perform(reordenacao("[\"" + imagemId + "\"]", tokenDeFora))
                .andExpect(status().isForbidden());
    }

    @Test
    void semTokenRecebe401() throws Exception {
        mvc.perform(envio(PNG)).andExpect(status().isUnauthorized());
    }

    @Test
    void arquivoQueNaoEhImagemRecebe400() throws Exception {
        mvc.perform(comToken(envio("não sou imagem".getBytes()), tokenAutor))
                .andExpect(status().isBadRequest());
    }

    @Test
    void legendaLongaDemaisRecebe400() throws Exception {
        mvc.perform(comToken(envio(PNG).param("legenda", "a".repeat(301)), tokenAutor))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A legenda deve ter no máximo 300 caracteres."));

        assertThat(imagens.findByEncontroIdOrderByPosicaoAscDataCriacaoAsc(aulaId)).isEmpty();
    }

    @Test
    void aulaInexistenteRecebe404() throws Exception {
        mvc.perform(comToken(get("/api/encontros/{id}/imagens", UUID.randomUUID()), tokenAutor))
                .andExpect(status().isNotFound());
    }
}
