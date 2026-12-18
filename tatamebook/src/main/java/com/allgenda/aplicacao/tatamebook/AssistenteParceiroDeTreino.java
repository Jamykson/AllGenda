package com.allgenda.aplicacao.tatamebook;

import java.time.Clock;
import java.time.format.DateTimeFormatter;

import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.allgenda.aplicacao.tatamebook.model.Turma;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.assistente.AssistenteBase;
import com.allgenda.framework.assistente.JanelaDoMaterial;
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

// Ponto variável 3 no TatameBook: o assistente é um parceiro de treino experiente, que ajuda o aluno a revisar as
// técnicas anotadas pela turma. Herda todo o fluxo do AssistenteBase e sobrescreve dois ganchos:
//   - instrucoes(): a persona, com um limite de segurança (técnica nova se pratica com o professor; lesão é com
//     um profissional de saúde);
//   - janelaPadrao(): o período do material quando o aluno não escolhe um na pergunta. É o da turma
//     ("semanasPadraoDoAssistente": as últimas N semanas) ou, sem ele, todo o material. O aluno pode pedir mais ou menos
//     semanas, ou todo o material, em cada pergunta; o núcleo aplica a janela e mantém o treino em destaque.
@Service
public class AssistenteParceiroDeTreino extends AssistenteBase {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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
                reducao, modelo, limite, usuarioAutenticado, relogio, maximoImagens, maximoCaracteres);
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

    // o padrão da turma: as últimas "semanasPadraoDoAssistente" semanas ou, sem o campo, todo o material
    @Override
    protected JanelaDoMaterial janelaPadrao(Grupo turma) {
        // o grupo pode ser um proxy do Hibernate; unproxy devolve a Turma de verdade
        if (Hibernate.unproxy(turma) instanceof Turma t && t.getSemanasPadraoDoAssistente() != null) {
            return JanelaDoMaterial.ultimasSemanas(t.getSemanasPadraoDoAssistente());
        }
        return JanelaDoMaterial.tudo();
    }
}
