package com.allgenda.aplicacao.allgenda;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;

import com.allgenda.aplicacao.allgenda.model.Avaliacao;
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

// Ponto variável 2 no AllGenda: as recomendações de estudo de uma disciplina. Herda o fluxo do Recomendador e
// só sobrescreve gerar(), com quatro regras, nesta ordem (cada uma dá no máximo uma recomendação):
//   1. avaliação próxima: a prova ou entrega mais próxima, se faltam até 14 dias;
//   2. anotar a aula: a aula em destaque já aconteceu, não foi cancelada e a pessoa que pergunta ainda não
//      escreveu nenhuma anotação nela (do grupo ou privada); só informa, pois ela já está na página da aula;
//   3. revisar aula: a última aula que já passou e tem anotações do grupo, para perguntar ao assistente;
//   4. abrir encontro: o dono vê a próxima aula da recorrência que ainda não foi criada (até 7 dias à frente);
//      os demais veem a próxima aula já criada.
@Service
public class RecomendadorAllGenda extends Recomendador {

    static final int DIAS_DA_AVALIACAO_PROXIMA = 14;
    static final int DIAS_A_FRENTE_DA_AULA = 7;

    private static final DateTimeFormatter DIA_E_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public RecomendadorAllGenda(GrupoRepository grupoRepository, EncontroRepository encontroRepository,
                                EventoRepository eventoRepository, RecorrenciaRepository recorrenciaRepository,
                                AcessoAoGrupo acesso, Clock relogio) {
        super(grupoRepository, encontroRepository, eventoRepository, recorrenciaRepository, acesso, relogio);
    }

    @Override
    protected List<Recomendacao> gerar(ContextoDeRecomendacao contexto) {
        List<Recomendacao> recomendacoes = new ArrayList<>();
        recomendacoes.add(avaliacaoProxima(contexto));
        recomendacoes.add(anotarAula(contexto));
        recomendacoes.add(revisarAula(contexto));
        recomendacoes.add(abrirEncontro(contexto));
        return recomendacoes; // o núcleo tira os nulos e limita o tamanho
    }

    private Recomendacao avaliacaoProxima(ContextoDeRecomendacao contexto) {
        return contexto.eventos().stream()
                .map(Hibernate::unproxy) // pode ser proxy do Hibernate
                .filter(Avaliacao.class::isInstance)
                .map(Avaliacao.class::cast)
                .filter(avaliacao -> avaliacao.diasAteAvaliacao(contexto.hoje()) >= 0)
                .findFirst() // os eventos vêm em ordem de data
                .filter(avaliacao -> avaliacao.diasAteAvaliacao(contexto.hoje()) <= DIAS_DA_AVALIACAO_PROXIMA)
                .map(avaliacao -> {
                    String nome = avaliacao.getTipo() == null ? "Avaliação" : switch (avaliacao.getTipo()) {
                        case PROVA -> "Prova";
                        case ENTREGA -> "Entrega";
                    };
                    String peso = avaliacao.getPeso() == null ? "" : " (vale " + avaliacao.getPeso() + "%)";
                    String texto = nome + " \"" + avaliacao.getDescricao() + "\" " + quando(avaliacao.diasAteAvaliacao(contexto.hoje()))
                            + peso + ". Que tal revisar o conteúdo?";
                    String pergunta = "Monte um roteiro de estudo para \"" + avaliacao.getDescricao() + "\" ("
                            + avaliacao.getData().format(DATA) + ") com base nas anotações da disciplina.";
                    return new Recomendacao(texto, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, null, avaliacao.getData(), pergunta);
                })
                .orElse(null);
    }

    private static String quando(long dias) {
        if (dias == 0) {
            return "é hoje";
        }
        return dias == 1 ? "é amanhã" : "é em " + dias + " dias";
    }

    // vale por pessoa: quem já anotou na aula não recebe o lembrete, mesmo que outros ainda não tenham anotado
    private Recomendacao anotarAula(ContextoDeRecomendacao contexto) {
        Encontro aula = contexto.encontroEmDestaque();
        if (aula == null || aula.isCancelada() || aula.getData().isAfter(contexto.hoje()) || contexto.usuarioJaAnotou(aula)) {
            return null;
        }
        return new Recomendacao("Você ainda não anotou esta aula. Registre agora o que foi visto: suas anotações alimentam o assistente e ajudam o grupo.",
                AcaoSugerida.NENHUMA, aula.getId(), aula.getData(), null);
    }

    private Recomendacao revisarAula(ContextoDeRecomendacao contexto) {
        return contexto.encontros().reversed().stream() // da mais recente para a mais antiga
                .filter(aula -> !aula.isCancelada() && aula.getData().isBefore(contexto.hoje()))
                .filter(aula -> !anotacoesDoGrupo(aula).isEmpty())
                .findFirst()
                .map(aula -> {
                    String resumo = aula.resumo() == null || aula.resumo().isBlank() ? "" : " (" + aula.resumo() + ")";
                    String texto = "Revise a aula de " + aula.getData().format(DIA_E_MES) + resumo + " com o assistente.";
                    String pergunta = "Faça um resumo da aula de " + aula.getData().format(DATA) + " com base nas anotações.";
                    return new Recomendacao(texto, AcaoSugerida.PERGUNTAR_AO_ASSISTENTE, aula.getId(), aula.getData(), pergunta);
                })
                .orElse(null);
    }

    private Recomendacao abrirEncontro(ContextoDeRecomendacao contexto) {
        LocalDate hoje = contexto.hoje();
        if (contexto.usuarioEhDono() && contexto.recorrencia() != null) {
            for (int dias = 0; dias <= DIAS_A_FRENTE_DA_AULA; dias++) {
                LocalDate dia = hoje.plusDays(dias);
                boolean jaExiste = contexto.encontros().stream().anyMatch(aula -> aula.getData().equals(dia));
                if (contexto.recorrencia().ocorreEm(dia) && !jaExiste) {
                    return new Recomendacao("A aula de " + dia.format(DIA_E_MES) + " está na agenda e ainda não foi criada. Crie a aula.",
                            AcaoSugerida.ABRIR_ENCONTRO, null, dia, null);
                }
            }
        }
        return contexto.encontros().stream()
                .filter(aula -> !aula.isCancelada() && !aula.getData().isBefore(hoje))
                .filter(aula -> contexto.encontroEmDestaque() == null || !aula.getId().equals(contexto.encontroEmDestaque().getId()))
                .findFirst() // os encontros vêm em ordem de data
                .map(aula -> new Recomendacao("A próxima aula é em " + aula.getData().format(DIA_E_MES) + ". Dê uma olhada nela.",
                        AcaoSugerida.ABRIR_ENCONTRO, aula.getId(), aula.getData(), null))
                .orElse(null);
    }

    // as anotações que o grupo todo vê (as privadas não contam)
    private static List<Anotacao> anotacoesDoGrupo(Encontro aula) {
        return aula.getAnotacoes().stream().filter(a -> a.getVisibilidade() == VisibilidadeAnotacao.GRUPO).toList();
    }
}
