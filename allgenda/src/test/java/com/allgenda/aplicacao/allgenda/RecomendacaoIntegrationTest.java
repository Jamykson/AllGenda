package com.allgenda.aplicacao.allgenda;

import com.allgenda.framework.model.PapelParticipacao;
import com.allgenda.framework.dto.request.LoginRequestDTO;
import com.allgenda.framework.dto.request.UsuarioRequestDTO;
import com.allgenda.framework.dto.response.UsuarioResponseDTO;
import com.allgenda.aplicacao.allgenda.model.Avaliacao;
import com.allgenda.aplicacao.allgenda.model.Disciplina;
import com.allgenda.framework.model.Grupo;

import com.allgenda.framework.model.Participacao;
import com.allgenda.framework.model.StatusParticipacao;
import com.allgenda.aplicacao.allgenda.model.TipoAvaliacao;
import com.allgenda.framework.model.Usuario;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ParticipacaoRepository;
import com.allgenda.framework.repository.UsuarioRepository;
import com.allgenda.framework.service.AuthService;
import com.allgenda.framework.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest
@Transactional
class RecomendacaoIntegrationTest {

    private record Pessoa(Usuario usuario, String autorizacao) {}

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy filtros;
    @Autowired UsuarioService usuarios;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired AuthService auth;
    @Autowired GrupoRepository disciplinas;
    @Autowired ParticipacaoRepository participacoes;
    @Autowired EventoRepository avaliacoes;
    @Autowired com.allgenda.framework.repository.EncontroRepository encontros;
    @Autowired com.allgenda.framework.repository.AnotacaoRepository anotacoes;

    private MockMvc mvc;
    private Pessoa dono;
    private UUID disciplinaId;
    private Pessoa membro;
    private Pessoa estranho;

    @BeforeEach
    void preparar() {
        mvc = webAppContextSetup(context).addFilters(filtros).build();
        dono = novaPessoa("Dono");
        Disciplina disciplina = novaDisciplina("PDS");
        participar(dono, disciplina, PapelParticipacao.DONO, StatusParticipacao.ACEITO);
        disciplinaId = disciplina.getId();
        membro = novaPessoa("Membro");
        participar(membro, disciplina, PapelParticipacao.MEMBRO, StatusParticipacao.ACEITO);
        estranho = novaPessoa("Estranho");
    }

    private Pessoa novaPessoa(String prefixo) {
        String sufixo = UUID.randomUUID().toString();
        String email = prefixo.toLowerCase() + "-" + sufixo + "@example.com";
        UsuarioResponseDTO criado = usuarios.cadastrar(new UsuarioRequestDTO(prefixo + " " + sufixo, email, "senha-forte-123"));
        String autorizacao = "Bearer " + auth.login(new LoginRequestDTO(email, "senha-forte-123")).token();
        return new Pessoa(usuarioRepository.findById(criado.id()).orElseThrow(), autorizacao);
    }

    private Disciplina novaDisciplina(String nome) {
        Disciplina disciplina = new Disciplina();
        disciplina.setCodigo("DIM0138");
        disciplina.setProfessor("Profa. Ana");
        disciplina.setSemestre("2026.2");
        disciplina.setNome(nome);
        return disciplinas.saveAndFlush(disciplina);
    }

    private void participar(Pessoa pessoa, Grupo disciplina, PapelParticipacao papel, StatusParticipacao status) {
        Participacao participacao = new Participacao();
        participacao.setUsuario(pessoa.usuario());
        participacao.setGrupo(disciplina);
        participacao.setPapel(papel);
        participacao.setStatus(status);
        participacoes.saveAndFlush(participacao);
    }

    private ResultActions recomendacoes(Pessoa quem, UUID disciplina, String aulaId) throws Exception {
        var requisicao = get("/api/disciplinas/{id}/recomendacoes", disciplina).header("Authorization", quem.autorizacao());
        return mvc.perform(aulaId == null ? requisicao : requisicao.param("aulaId", aulaId));
    }

    @Test
    void participanteRecebeAListaEQuemNaoParticipaRecebe403() throws Exception {
        recomendacoes(dono, disciplinaId, null).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        recomendacoes(membro, disciplinaId, null).andExpect(status().isOk());
        recomendacoes(estranho, disciplinaId, null).andExpect(status().isForbidden());
        mvc.perform(get("/api/disciplinas/{id}/recomendacoes", disciplinaId)).andExpect(status().isUnauthorized());
    }

    @Test
    void disciplinaOuAulaInexistenteDa404() throws Exception {
        recomendacoes(dono, UUID.randomUUID(), null).andExpect(status().isNotFound());
        recomendacoes(dono, disciplinaId, UUID.randomUUID().toString()).andExpect(status().isNotFound());
    }

    @Test
    void umaAvaliacaoProximaApareceNaListaEAulaDeOutraDisciplinaDa404() throws Exception {
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setGrupo(disciplinas.findById(disciplinaId).orElseThrow());
        avaliacao.setDescricao("Prova 1");
        avaliacao.setData(java.time.LocalDate.now().plusDays(3));
        avaliacao.setTipo(TipoAvaliacao.PROVA);
        avaliacoes.saveAndFlush(avaliacao);

        recomendacoes(membro, disciplinaId, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].acao").value("PERGUNTAR_AO_ASSISTENTE"))
                .andExpect(jsonPath("$[0].texto").value(org.hamcrest.Matchers.containsString("Prova 1")))
                .andExpect(jsonPath("$[0].pergunta").isNotEmpty());

        Disciplina outra = novaDisciplina("Outra");
        participar(dono, outra, PapelParticipacao.DONO, StatusParticipacao.ACEITO);
        com.allgenda.aplicacao.allgenda.model.Aula aula = new com.allgenda.aplicacao.allgenda.model.Aula();
        aula.setGrupo(outra);
        aula.setData(java.time.LocalDate.now());
        aula.setHorario("08:00");
        var aulaSalva = encontros.saveAndFlush(aula);
        recomendacoes(dono, disciplinaId, aulaSalva.getId().toString()).andExpect(status().isNotFound());
    }

    @Test
    void lembreteDeAnotarVaiSoParaQuemAindaNaoAnotouNaAula() throws Exception {
        com.allgenda.aplicacao.allgenda.model.Aula aula = new com.allgenda.aplicacao.allgenda.model.Aula();
        aula.setGrupo(disciplinas.findById(disciplinaId).orElseThrow());
        aula.setData(java.time.LocalDate.now().minusDays(1));
        aula.setHorario("08:00");
        String aulaId = encontros.saveAndFlush(aula).getId().toString();

        // ninguém anotou: os dois recebem o lembrete
        recomendacoes(dono, disciplinaId, aulaId).andExpect(jsonPath("$[0].texto").value(org.hamcrest.Matchers.startsWith("Você ainda não anotou")));
        recomendacoes(membro, disciplinaId, aulaId).andExpect(jsonPath("$[0].texto").value(org.hamcrest.Matchers.startsWith("Você ainda não anotou")));

        // o dono anota: o lembrete some só para ele
        var anotacao = new com.allgenda.framework.model.Anotacao();
        anotacao.setEncontro(aula);
        anotacao.setAutor(dono.usuario());
        anotacao.setConteudo("Strategy e Observer");
        anotacao.setDataCriacao(java.time.LocalDateTime.now());
        anotacoes.saveAndFlush(anotacao);
        aula.getAnotacoes().add(anotacao); // o teste roda numa só transação: mantém a coleção da aula em dia

        recomendacoes(dono, disciplinaId, aulaId).andExpect(jsonPath("$[?(@.acao == 'NENHUMA')]").isEmpty());
        recomendacoes(membro, disciplinaId, aulaId).andExpect(jsonPath("$[0].texto").value(org.hamcrest.Matchers.startsWith("Você ainda não anotou")));
    }
}
