package com.allgenda.aplicacao.tatamebook;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.assistente.AssistenteBase;
import com.allgenda.framework.assistente.ContextoDoAssistente;
import com.allgenda.framework.assistente.LimitePerguntasAssistente;
import com.allgenda.framework.assistente.ModeloDeLinguagem;
import com.allgenda.framework.model.Anotacao;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.model.ImagemEncontro;
import com.allgenda.framework.repository.AnotacaoRepository;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.service.ArmazenamentoService;
import com.allgenda.framework.service.ReducaoDeImagem;
import com.allgenda.framework.service.UsuarioAutenticado;

// Ponto variável 3 no TatameBook: o assistente é um parceiro de treino experiente, que ajuda o aluno a revisar as
// técnicas anotadas pela turma. Herda todo o fluxo do AssistenteBase e sobrescreve os dois ganchos:
//   - instrucoes(): a persona, com um limite de segurança (técnica nova se pratica com o professor; lesão é com
//     um profissional de saúde);
//   - selecionarContexto(): por tempo. Sem "semanasDoAssistente" na turma, o assistente usa todo o material (como
//     o AllGenda); com ele, só o material dos treinos das últimas N semanas, contadas a partir de hoje. Se nada
//     cair na janela, volta a usar todo o material, em vez de responder sem nada.
@Service
public class AssistenteParceiroDeTreino extends AssistenteBase {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Clock relogio;

    public AssistenteParceiroDeTreino(EncontroRepository encontroRepository,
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
                reducao, modelo, limite, usuarioAutenticado, maximoImagens, maximoCaracteres);
        this.relogio = relogio;
    }

    @Override
    protected String instrucoes(Grupo turma, Encontro treinoEmDestaque) {
        StringBuilder texto = new StringBuilder("Você é o parceiro de treino da turma \"")
                .append(turma.rotulo()).append("\" no TatameBook: um praticante experiente e paciente, que ajuda os ")
                .append("alunos a revisar e organizar as técnicas que a turma registrou nas anotações. Explique com clareza, ")
                .append("passo a passo quando ajudar, mas sem inventar técnicas ou detalhes que não estão no material. ")
                .append("Lembre que técnica nova se pratica com o professor e com um parceiro, nunca sozinho a partir do texto. ")
                .append("Você não dá diagnóstico nem orientação médica: se alguém relatar dor ou lesão, recomende procurar ")
                .append("um profissional de saúde.");
        if (treinoEmDestaque != null) {
            String resumo = treinoEmDestaque.resumo() == null || treinoEmDestaque.resumo().isBlank()
                    ? "" : " (" + treinoEmDestaque.resumo() + ")";
            texto.append("\n\nA pessoa está na página do treino de ").append(treinoEmDestaque.getData().format(DATA))
                    .append(resumo).append(". Quando a pergunta não disser de qual treino fala, considere esse treino primeiro.");
        }
        return texto.append("\n\nResponda em português do Brasil, em Markdown, de forma clara e direta.").toString();
    }

    // Só o material das últimas N semanas, quando a turma pede. O núcleo já tirou as anotações privadas antes de
    // chamar este gancho, e descarta o que for acrescentado aqui.
    @Override
    protected ContextoDoAssistente selecionarContexto(ContextoDoAssistente contexto) {
        Integer semanas = semanasDaTurma(contexto);
        if (semanas == null) {
            return contexto;
        }
        LocalDate inicio = LocalDate.now(relogio).minusWeeks(semanas);
        List<Anotacao> anotacoes = contexto.anotacoes().stream()
                .filter(anotacao -> naJanela(anotacao.getEncontro(), inicio))
                .toList();
        List<ImagemEncontro> imagens = contexto.imagens().stream()
                .filter(imagem -> naJanela(imagem.getEncontro(), inicio))
                .toList();
        if (anotacoes.isEmpty() && imagens.isEmpty()) {
            return contexto; // nada na janela: melhor usar todo o material do que responder sem nada
        }
        return new ContextoDoAssistente(anotacoes, imagens, contexto.destaque(), contexto.foco());
    }

    private static boolean naJanela(Encontro encontro, LocalDate inicio) {
        return encontro != null && !encontro.getData().isBefore(inicio);
    }

    // O contexto não traz o grupo: a turma vem do treino em destaque, da primeira anotação ou da primeira imagem
    // (todos são da mesma turma). Sem nenhum deles, não há material a filtrar.
    private static Integer semanasDaTurma(ContextoDoAssistente contexto) {
        Encontro algumTreino = contexto.destaque() != null ? contexto.destaque()
                : !contexto.anotacoes().isEmpty() ? contexto.anotacoes().getFirst().getEncontro()
                : !contexto.imagens().isEmpty() ? contexto.imagens().getFirst().getEncontro()
                : null;
        if (algumTreino == null || algumTreino.getGrupo() == null) {
            return null;
        }
        // o grupo pode ser um proxy do Hibernate; unproxy devolve a Turma de verdade
        return Hibernate.unproxy(algumTreino.getGrupo()) instanceof Turma turma ? turma.getSemanasDoAssistente() : null;
    }
}
