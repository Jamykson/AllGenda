package com.allgenda.aplicacao.allgenda;

import java.time.Clock;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.assistente.AssistenteBase;
import com.allgenda.framework.assistente.LimitePerguntasAssistente;
import com.allgenda.framework.assistente.ModeloDeLinguagem;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.repository.AnotacaoRepository;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.service.ArmazenamentoService;
import com.allgenda.framework.service.ReducaoDeImagem;
import com.allgenda.framework.service.UsuarioAutenticado;

// Ponto variável 3 no AllGenda: o assistente é um tutor de estudos da disciplina. Herda todo o fluxo do
// AssistenteBase e só sobrescreve instrucoes(), a persona; o contexto continua o padrão do núcleo (a
// disciplina inteira, sem as anotações privadas).
@Service
public class AssistenteTutor extends AssistenteBase {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public AssistenteTutor(EncontroRepository encontroRepository,
                           GrupoRepository grupoRepository,
                           AnotacaoRepository anotacaoRepository,
                           ImagemEncontroRepository imagemEncontroRepository,
                           AcessoAoGrupo acesso,
                           ArmazenamentoService armazenamento,
                           ReducaoDeImagem reducao,
                           ModeloDeLinguagem modelo,
                           LimitePerguntasAssistente limite,
                           UsuarioAutenticado usuarioAutenticado,
                           Clock relogio,
                           @Value("${app.assistente.maximo-imagens}") int maximoImagens,
                           @Value("${app.assistente.maximo-caracteres}") int maximoCaracteres) {
        super(encontroRepository, grupoRepository, anotacaoRepository, imagemEncontroRepository, acesso, armazenamento,
                reducao, modelo, limite, usuarioAutenticado, relogio, maximoImagens, maximoCaracteres);
    }

    @Override
    protected String instrucoes(Grupo disciplina, Encontro aulaEmDestaque) {
        StringBuilder texto = new StringBuilder("Você é o assistente de estudos do AllGenda e ajuda um aluno a estudar a disciplina de ")
                .append(disciplina.rotulo()).append('.');
        if (aulaEmDestaque != null) {
            String resumo = aulaEmDestaque.resumo() == null || aulaEmDestaque.resumo().isBlank()
                    ? "" : " (" + aulaEmDestaque.resumo() + ")";
            texto.append("\n\nO aluno está na página da aula de ").append(aulaEmDestaque.getData().format(DATA)).append(resumo)
                    .append(". Quando a pergunta não disser de qual aula fala, considere essa aula primeiro, mas use o ")
                    .append("material de toda a disciplina quando ajudar.");
        }
        return texto.append("\n\nResponda em português do Brasil, em Markdown, de forma clara e direta.").toString();
    }
}
