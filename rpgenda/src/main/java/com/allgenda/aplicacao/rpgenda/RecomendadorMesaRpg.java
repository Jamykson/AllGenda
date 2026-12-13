package com.allgenda.aplicacao.rpgenda;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;

import com.allgenda.aplicacao.rpgenda.model.Sessao;
import com.allgenda.aplicacao.rpgenda.model.SessaoEspecial;
import com.allgenda.aplicacao.rpgenda.model.TipoSessaoEspecial;

import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.model.Anotacao;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.VisibilidadeAnotacao;
import com.allgenda.framework.recomendacao.AcaoSugerida;
import com.allgenda.framework.recomendacao.ContextoDeRecomendacao;
import com.allgenda.framework.recomendacao.Recomendacao;
import com.allgenda.framework.recomendacao.Recomendador;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.RecorrenciaRepository;

// Ponto variável 2 no RPGenda: as recomendações da mesa de uma campanha. Herda o fluxo do Recomendador e só
// sobrescreve gerar(), com as regras abaixo, nesta ordem (cada uma dá no máximo uma recomendação):
//   1. relembrar a última sessão: a última sessão dos últimos 7 dias (sem ser cancelada) que tem anotações do
//      grupo, para perguntar ao cronista;
//   2. lembrar o mestre: o dono vê a próxima sessão da recorrência que ainda não foi criada (até 7 dias à frente);
//   3. lembrar de anotar: a última sessão (de hoje até 2 dias atrás) em que a pessoa que pergunta ainda não
//      escreveu nenhuma anotação; vale por pessoa, inclusive o mestre; só informa, pois a página da sessão já
//      tem o campo de anotação;
//   4. resumir o arco: uma sessão especial FINAL_DE_ARCO está entre hoje e 7 dias à frente (diasAteSessao); o
//      arco a resumir é o da última sessão comum que já aconteceu, e o cronista é chamado a partir dela.
@Service
public class RecomendadorMesaRpg extends Recomendador {

    static final int DIAS_PARA_RELEMBRAR = 7;
    static final int DIAS_A_FRENTE_DA_SESSAO = 7;
    static final int DIAS_PARA_ANOTAR = 2;
    static final int DIAS_DO_FINAL_DE_ARCO = 7;

    private static final DateTimeFormatter DIA_E_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public RecomendadorMesaRpg(GrupoRepository grupoRepository, EncontroRepository encontroRepository,
                               EventoRepository eventoRepository, RecorrenciaRepository recorrenciaRepository,
                               AcessoAoGrupo acesso, Clock relogio) {
        super(grupoRepository, encontroRepository, eventoRepository, recorrenciaRepository, acesso, relogio);
    }

    @Override
    protected List<Recomendacao> gerar(ContextoDeRecomendacao contexto) {
        List<Recomendacao> recomendacoes = new ArrayList<>();
        recomendacoes.add(relembrarUltimaSessao(contexto));
        recomendacoes.add(lembrarOMestre(contexto));
        recomendacoes.add(lembrarDeAnotar(contexto));
        recomendacoes.add(resumirArco(contexto));
        return recomendacoes; // o núcleo tira os nulos e limita o tamanho
    }

    // a última sessão não cancelada que já aconteceu (hoje conta) e está dentro dos últimos "dias" dias
    private static Encontro ultimaSessaoDosUltimosDias(ContextoDeRecomendacao contexto, int dias) {
        LocalDate hoje = contexto.hoje();
        return contexto.encontros().reversed().stream() // da mais recente para a mais antiga
                .filter(sessao -> !sessao.isCancelada())
                .filter(sessao -> !sessao.getData().isAfter(hoje) && !sessao.getData().isBefore(hoje.minusDays(dias)))
                .findFirst()
                .orElse(null);
    }

    private Recomendacao relembrarUltimaSessao(ContextoDeRecomendacao contexto) {
        Encontro sessao = ultimaSessaoDosUltimosDias(contexto, DIAS_PARA_RELEMBRAR);
        if (sessao == null || anotacoesDoGrupo(sessao).isEmpty()) {
            return null; // sem anotações do grupo não há o que o cronista relembrar
        }
        String texto = "Relembre a última sessão (" + sessao.getData().format(DIA_E_MES) + " · " + sessao.resumo()
                + ") com o cronista antes de a mesa se reunir de novo.";
        String pergunta = "Relembre a sessão de " + sessao.getData().format(DATA) + " e o que ficou em aberto, com base nas anotações.";
        return new Recomendacao(texto, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, sessao.getId(), sessao.getData(), pergunta);
    }

    private Recomendacao lembrarOMestre(ContextoDeRecomendacao contexto) {
        if (!contexto.usuarioEhDono() || contexto.recorrencia() == null) {
            return null;
        }
        LocalDate hoje = contexto.hoje();
        for (int dias = 0; dias <= DIAS_A_FRENTE_DA_SESSAO; dias++) {
            LocalDate dia = hoje.plusDays(dias);
            boolean jaExiste = contexto.encontros().stream().anyMatch(sessao -> sessao.getData().equals(dia));
            if (contexto.recorrencia().ocorreEm(dia) && !jaExiste) {
                return new Recomendacao("A sessão de " + dia.format(DIA_E_MES) + " está na agenda da mesa e ainda não foi criada. Crie a sessão para os aventureiros.",
                        AcaoSugerida.ABRIR_ENCONTRO, null, dia, null);
            }
        }
        return null;
    }

    // vale por pessoa: quem já anotou na sessão não recebe o lembrete, mesmo que outros ainda não tenham anotado
    private Recomendacao lembrarDeAnotar(ContextoDeRecomendacao contexto) {
        Encontro sessao = ultimaSessaoDosUltimosDias(contexto, DIAS_PARA_ANOTAR);
        if (sessao == null || contexto.usuarioJaAnotou(sessao)) {
            return null;
        }
        return new Recomendacao("Você ainda não anotou a sessão de " + sessao.getData().format(DIA_E_MES)
                + ". Registre agora o que seu personagem viveu: suas anotações alimentam o cronista e ajudam a mesa.",
                AcaoSugerida.NENHUMA, sessao.getId(), sessao.getData(), null);
    }

    // O final de arco mais próximo (de hoje a 7 dias) pede um resumo do arco que está terminando. Qual arco? O da
    // última sessão comum já realizada: é onde a história está. Sem sessão realizada, não há arco a resumir.
    private Recomendacao resumirArco(ContextoDeRecomendacao contexto) {
        LocalDate hoje = contexto.hoje();
        SessaoEspecial finalDeArco = contexto.eventos().stream()
                .map(Hibernate::unproxy) // pode ser proxy do Hibernate
                .filter(SessaoEspecial.class::isInstance)
                .map(SessaoEspecial.class::cast)
                .filter(especial -> especial.getTipo() == TipoSessaoEspecial.FINAL_DE_ARCO)
                .filter(especial -> especial.diasAteSessao(hoje) >= 0)
                .findFirst() // os eventos vêm em ordem de data
                .filter(especial -> especial.diasAteSessao(hoje) <= DIAS_DO_FINAL_DE_ARCO)
                .orElse(null);
        if (finalDeArco == null) {
            return null;
        }
        Sessao ultima = contexto.encontros().reversed().stream() // da mais recente para a mais antiga
                .map(Hibernate::unproxy)
                .filter(Sessao.class::isInstance)
                .map(Sessao.class::cast)
                .filter(sessao -> !sessao.isCancelada() && !sessao.getData().isAfter(hoje))
                .findFirst()
                .orElse(null);
        if (ultima == null) {
            return null;
        }
        String texto = "O final do arco \"" + ultima.getArco() + "\" " + quando(finalDeArco.diasAteSessao(hoje))
                + ". Peça ao cronista um resumo do arco antes da mesa se reunir.";
        String pergunta = "Resuma o arco \"" + ultima.getArco() + "\": os principais acontecimentos, personagens e o que ainda está em aberto.";
        // encontroId = a última sessão: assim o cronista recebe o arco dela como destaque (veja o AssistenteCronista)
        return new Recomendacao(texto, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, ultima.getId(), finalDeArco.getData(), pergunta);
    }

    private static String quando(long dias) {
        if (dias == 0) {
            return "é hoje";
        }
        return dias == 1 ? "é amanhã" : "é em " + dias + " dias";
    }

    // as anotações que o grupo todo vê (as privadas não contam)
    private static List<Anotacao> anotacoesDoGrupo(Encontro sessao) {
        return sessao.getAnotacoes().stream().filter(a -> a.getVisibilidade() == VisibilidadeAnotacao.GRUPO).toList();
    }
}
