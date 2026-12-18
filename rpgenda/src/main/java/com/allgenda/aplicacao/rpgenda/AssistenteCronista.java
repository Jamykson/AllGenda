package com.allgenda.aplicacao.rpgenda;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.allgenda.aplicacao.rpgenda.model.Sessao;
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

// Ponto variável 3 no RPGenda: o assistente é o Cronista da campanha, um NPC otimista que relembra as
// aventuras da mesa. Herda todo o fluxo do AssistenteBase e sobrescreve os dois ganchos:
//   - instrucoes(): a persona (diferente do tutor do AllGenda);
//   - selecionarContexto(): o cronista só enxerga o material do arco em foco, para não misturar as histórias
//     de arcos diferentes. O arco em foco é o da sessão em destaque; sem destaque, o da sessão mais recente
//     que tem anotações. Sem arco identificável, o contexto fica como o núcleo montou (a campanha toda).
@Service
public class AssistenteCronista extends AssistenteBase {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public AssistenteCronista(EncontroRepository encontroRepository,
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
    protected String instrucoes(Grupo campanha, Encontro sessaoEmDestaque) {
        StringBuilder texto = new StringBuilder("Você é o Cronista da campanha \"")
                .append(campanha.rotulo()).append("\" no RPGenda: uma entidade otimista, sempre animada para ajudar e ")
                .append("conversar, cujo dever é guiar os aventureiros na hora de relembrar o que já aconteceu, em forma de ")
                .append("crônica. O que você sabe vem das anotações que a mesa guarda de cada sessão (escritas fora do ")
                .append("roleplay) e do que os aventureiros te contam. Quando isso não bastar, aja como quem não se lembra ")
                .append("bem daquilo ou nunca ouviu falar: nunca invente. Fale com bom humor e entusiasmo, como alguém que ")
                .append("viveu cada sessão ao lado deles, e mantenha-se sempre no personagem.");
        if (sessaoEmDestaque != null) {
            String resumo = sessaoEmDestaque.resumo() == null || sessaoEmDestaque.resumo().isBlank()
                    ? "" : " (" + sessaoEmDestaque.resumo() + ")";
            texto.append("\n\nA pessoa está na sessão de ").append(sessaoEmDestaque.getData().format(DATA)).append(resumo)
                    .append("; sem outra indicação, fale dessa sessão.");
        }
        return texto.append("\n\nResponda em português do Brasil, em Markdown.").toString();
    }

    // Só o material do arco em foco. O núcleo já tirou as anotações privadas antes de chamar este gancho.
    @Override
    protected ContextoDoAssistente selecionarContexto(ContextoDoAssistente contexto) {
        String arco = arcoEmFoco(contexto);
        if (arco == null) {
            return contexto;
        }
        List<Anotacao> anotacoes = contexto.anotacoes().stream()
                .filter(anotacao -> arco.equals(arcoDe(anotacao.getEncontro())))
                .toList();
        List<ImagemEncontro> imagens = contexto.imagens().stream()
                .filter(imagem -> arco.equals(arcoDe(imagem.getEncontro())))
                .toList();
        return new ContextoDoAssistente(anotacoes, imagens, contexto.destaque(), contexto.foco());
    }

    private static String arcoEmFoco(ContextoDoAssistente contexto) {
        String arcoDoDestaque = arcoDe(contexto.destaque());
        if (arcoDoDestaque != null) {
            return arcoDoDestaque;
        }
        // as anotações vêm em ordem cronológica: a última de uma sessão é a mais recente
        for (Anotacao anotacao : contexto.anotacoes().reversed()) {
            String arco = arcoDe(anotacao.getEncontro());
            if (arco != null) {
                return arco;
            }
        }
        return null;
    }

    // o encontro pode ser um proxy do Hibernate; unproxy devolve a Sessao de verdade
    private static String arcoDe(Encontro encontro) {
        return encontro != null && Hibernate.unproxy(encontro) instanceof Sessao sessao ? sessao.getArco() : null;
    }
}
