package com.allgenda.aplicacao.tatamebook;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;

import com.allgenda.aplicacao.tatamebook.model.EventoTatame;
import com.allgenda.aplicacao.tatamebook.model.Treino;
import com.allgenda.framework.acesso.AcessoAoGrupo;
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

// Ponto variável 2 no TatameBook: as recomendações de uma turma de artes marciais. Herda o fluxo do Recomendador
// e só sobrescreve gerar(), com as regras abaixo, nesta ordem (cada uma dá no máximo uma recomendação):
//   1. evento próximo: o evento mais próximo entre hoje e 14 dias à frente. Exame de graduação, campeonato e
//      apresentação trazem uma pergunta pronta ao parceiro de treino; os outros tipos só avisam;
//   2. tema repetido: o treino em foco (o da página ou, na página da turma, o próximo treino já criado) tem o
//      mesmo tema de um treino anterior com anotações do grupo; sugere revisar o que foi anotado naquela vez.
//      O tema padrão ("Treino") não conta;
//   3. anotar o treino: o último treino (de hoje até 2 dias atrás) em que a pessoa que pergunta ainda não
//      escreveu nenhuma anotação; vale por pessoa, inclusive o professor; só informa;
//   4. criar o treino: o professor vê o próximo treino da recorrência que ainda não foi criado (até 7 dias à frente).
@Service
public class RecomendadorTatameBook extends Recomendador {

    static final int DIAS_DO_EVENTO_PROXIMO = 14;
    static final int DIAS_PARA_ANOTAR = 2;
    static final int DIAS_A_FRENTE_DO_TREINO = 7;

    private static final DateTimeFormatter DIA_E_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public RecomendadorTatameBook(GrupoRepository grupoRepository, EncontroRepository encontroRepository,
                                  EventoRepository eventoRepository, RecorrenciaRepository recorrenciaRepository,
                                  AcessoAoGrupo acesso, Clock relogio) {
        super(grupoRepository, encontroRepository, eventoRepository, recorrenciaRepository, acesso, relogio);
    }

    @Override
    protected List<Recomendacao> gerar(ContextoDeRecomendacao contexto) {
        List<Recomendacao> recomendacoes = new ArrayList<>();
        recomendacoes.add(eventoProximo(contexto));
        recomendacoes.add(temaRepetido(contexto));
        recomendacoes.add(anotarTreino(contexto));
        recomendacoes.add(criarTreino(contexto));
        return recomendacoes; // o núcleo tira os nulos e limita o tamanho
    }

    private Recomendacao eventoProximo(ContextoDeRecomendacao contexto) {
        LocalDate hoje = contexto.hoje();
        EventoTatame evento = contexto.eventos().stream()
                .map(Hibernate::unproxy) // pode ser proxy do Hibernate
                .filter(EventoTatame.class::isInstance)
                .map(EventoTatame.class::cast)
                .filter(e -> e.diasAteEvento(hoje) >= 0)
                .findFirst() // os eventos vêm em ordem de data
                .filter(e -> e.diasAteEvento(hoje) <= DIAS_DO_EVENTO_PROXIMO)
                .orElse(null);
        if (evento == null) {
            return null;
        }
        String quando = evento.getTipo().getRotulo() + " \"" + evento.getDescricao() + "\" " + quando(evento.diasAteEvento(hoje)) + ".";
        String data = evento.getData().format(DATA);
        return switch (evento.getTipo()) {
            case EXAME_DE_GRADUACAO -> perguntar(quando + " Revise com o parceiro de treino as técnicas treinadas.", evento,
                    "Monte um roteiro de revisão para o exame \"" + evento.getDescricao() + "\" (" + data
                            + ") com as técnicas dos treinos anotados da turma.");
            case CAMPEONATO -> perguntar(quando + " Revise com o parceiro de treino o que foi anotado nos treinos de sparring.", evento,
                    "Com base nas anotações dos treinos, principalmente os de sparring, revise o que funcionou e o que "
                            + "preciso ajustar para o campeonato \"" + evento.getDescricao() + "\" (" + data + ").");
            case APRESENTACAO -> perguntar(quando + " Revise com o parceiro de treino os katas e as formas anotados.", evento,
                    "Revise os katas e as formas anotados nos treinos para a apresentação \"" + evento.getDescricao()
                            + "\" (" + data + ").");
            default -> new Recomendacao(quando, AcaoSugerida.NENHUMA, null, evento.getData(), null);
        };
    }

    private static Recomendacao perguntar(String texto, EventoTatame evento, String pergunta) {
        return new Recomendacao(texto, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, null, evento.getData(), pergunta);
    }

    private static String quando(long dias) {
        if (dias == 0) {
            return "é hoje";
        }
        return dias == 1 ? "é amanhã" : "é em " + dias + " dias";
    }

    // As técnicas voltam ao longo do ano: quando o treino em foco repete o tema de um treino anterior que tem
    // anotações do grupo, vale revisar o que foi anotado daquela vez. O encontroId é o treino anterior, para o
    // parceiro de treino recebê-lo como destaque.
    private Recomendacao temaRepetido(ContextoDeRecomendacao contexto) {
        Treino emFoco = treinoEmFoco(contexto);
        if (emFoco == null || emFoco.temTemaPadrao()) {
            return null;
        }
        String tema = normalizar(emFoco.getTema());
        Treino anterior = contexto.encontros().reversed().stream() // do mais recente para o mais antigo
                .map(Hibernate::unproxy)
                .filter(Treino.class::isInstance)
                .map(Treino.class::cast)
                .filter(treino -> !treino.isCancelada() && treino.getData().isBefore(emFoco.getData()))
                .filter(treino -> tema.equals(normalizar(treino.getTema())))
                .filter(treino -> treino.getAnotacoes().stream().anyMatch(a -> a.getVisibilidade() == VisibilidadeAnotacao.GRUPO))
                .findFirst()
                .orElse(null);
        if (anterior == null) {
            return null;
        }
        String texto = "Vocês já treinaram \"" + anterior.getTema() + "\" em " + anterior.getData().format(DIA_E_MES)
                + ". Revise com o parceiro de treino o que foi anotado naquela vez.";
        String pergunta = "Resuma o que foi anotado no treino de " + anterior.getData().format(DATA) + " sobre \""
                + anterior.getTema() + "\", para eu revisar antes de treinar de novo.";
        return new Recomendacao(texto, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, anterior.getId(), anterior.getData(), pergunta);
    }

    // o treino da página; na página da turma, o próximo treino já criado (de hoje em diante, sem os cancelados)
    private static Treino treinoEmFoco(ContextoDeRecomendacao contexto) {
        if (contexto.encontroEmDestaque() != null) {
            return Hibernate.unproxy(contexto.encontroEmDestaque()) instanceof Treino treino ? treino : null;
        }
        return contexto.encontros().stream() // os encontros vêm em ordem de data
                .map(Hibernate::unproxy)
                .filter(Treino.class::isInstance)
                .map(Treino.class::cast)
                .filter(treino -> !treino.isCancelada() && !treino.getData().isBefore(contexto.hoje()))
                .findFirst()
                .orElse(null);
    }

    // "Passagem  de Guarda " e "passagem de guarda" são o mesmo tema
    private static String normalizar(String tema) {
        return Objects.requireNonNullElse(tema, "").strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    // vale por pessoa: quem já anotou no treino não recebe o lembrete, mesmo que outros ainda não tenham anotado
    private Recomendacao anotarTreino(ContextoDeRecomendacao contexto) {
        LocalDate hoje = contexto.hoje();
        Encontro treino = contexto.encontros().reversed().stream() // do mais recente para o mais antigo
                .filter(t -> !t.isCancelada())
                .filter(t -> !t.getData().isAfter(hoje) && !t.getData().isBefore(hoje.minusDays(DIAS_PARA_ANOTAR)))
                .findFirst()
                .orElse(null);
        if (treino == null || contexto.usuarioJaAnotou(treino)) {
            return null;
        }
        return new Recomendacao("Você ainda não anotou o treino de " + treino.getData().format(DIA_E_MES)
                + ". Registre as técnicas enquanto estão frescas: suas anotações alimentam o parceiro de treino e ajudam a turma.",
                AcaoSugerida.NENHUMA, treino.getId(), treino.getData(), null);
    }

    private Recomendacao criarTreino(ContextoDeRecomendacao contexto) {
        if (!contexto.usuarioEhDono() || contexto.recorrencia() == null) {
            return null;
        }
        LocalDate hoje = contexto.hoje();
        for (int dias = 0; dias <= DIAS_A_FRENTE_DO_TREINO; dias++) {
            LocalDate dia = hoje.plusDays(dias);
            boolean jaExiste = contexto.encontros().stream().anyMatch(treino -> treino.getData().equals(dia));
            if (contexto.recorrencia().ocorreEm(dia) && !jaExiste) {
                return new Recomendacao("O treino de " + dia.format(DIA_E_MES) + " está na agenda da turma e ainda não foi criado. Crie o treino.",
                        AcaoSugerida.ABRIR_ENCONTRO, null, dia, null);
            }
        }
        return null;
    }
}
