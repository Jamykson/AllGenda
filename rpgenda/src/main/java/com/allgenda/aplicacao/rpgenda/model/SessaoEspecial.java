package com.allgenda.aplicacao.rpgenda.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

// Evento do RPGenda: uma sessão especial da campanha (one-shot, sessão zero, luta com boss, final de arco ou de
// campanha). Diferente da Sessao, que é um encontro recorrente, ela é um acontecimento marcado numa data, e o
// que a aplicação precisa saber dela é quanto falta (diasAteSessao): as recomendações usam isso para avisar.
@Entity
@Table(name = "sessoes_especiais")
public class SessaoEspecial extends Evento {

    private static final int DURACAO_MINIMA_HORAS = 1;
    private static final int DURACAO_MAXIMA_HORAS = 24;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoSessaoEspecial tipo;

    // duração prevista em horas (1 a 24); opcional, porque nem sempre se sabe quanto vai durar
    @Column(name = "duracao_estimada_horas")
    private Integer duracaoEstimadaHoras;

    // Validação da aplicação: o núcleo chama antes de gravar.
    @Override
    public void validarAplicacao() {
        if (tipo == null) {
            throw new RequisicaoInvalidaException("O tipo da sessão especial é obrigatório: ONE_SHOT, SESSAO_ZERO, "
                    + "LUTA_COM_BOSS, FINAL_DE_CAMPANHA ou FINAL_DE_ARCO.");
        }
        if (duracaoEstimadaHoras != null
                && (duracaoEstimadaHoras < DURACAO_MINIMA_HORAS || duracaoEstimadaHoras > DURACAO_MAXIMA_HORAS)) {
            throw new RequisicaoInvalidaException("A duração estimada deve estar entre " + DURACAO_MINIMA_HORAS
                    + " e " + DURACAO_MAXIMA_HORAS + " horas.");
        }
    }

    // quantos dias faltam da data "hoje" até a sessão especial (negativo se já passou)
    public long diasAteSessao(LocalDate hoje) {
        return ChronoUnit.DAYS.between(hoje, getData());
    }

    public TipoSessaoEspecial getTipo() {
        return tipo;
    }

    public void setTipo(TipoSessaoEspecial tipo) {
        this.tipo = tipo;
    }

    public Integer getDuracaoEstimadaHoras() {
        return duracaoEstimadaHoras;
    }

    public void setDuracaoEstimadaHoras(Integer duracaoEstimadaHoras) {
        this.duracaoEstimadaHoras = duracaoEstimadaHoras;
    }
}
