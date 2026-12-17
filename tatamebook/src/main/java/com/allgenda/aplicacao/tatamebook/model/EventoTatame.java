package com.allgenda.aplicacao.tatamebook.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

// Evento do TatameBook: algo marcado na agenda da turma que não é um treino comum (exame de graduação,
// campeonato, seminário...). Não se chama só "Evento" para não confundir com a classe do núcleo da qual herda.
// O que a aplicação precisa saber dele é quanto falta (diasAteEvento): as recomendações usam isso para avisar.
@Entity
@Table(name = "eventos_tatame")
public class EventoTatame extends Evento {

    private static final int TAMANHO_LOCAL = 255;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoEvento tipo;

    @Column(name = "local", length = TAMANHO_LOCAL)
    private String local;

    // Validação da aplicação: o núcleo chama antes de gravar.
    @Override
    public void validarAplicacao() {
        if (tipo == null) {
            throw new RequisicaoInvalidaException("O tipo do evento é obrigatório: EXAME_DE_GRADUACAO, CAMPEONATO, "
                    + "SEMINARIO, TREINO_ABERTO, INTERCAMBIO, FESTIVAL_INTERNO, APRESENTACAO, SEM_TREINO ou OUTRO.");
        }
        if (local != null && local.length() > TAMANHO_LOCAL) {
            throw new RequisicaoInvalidaException("O local do evento deve ter no máximo " + TAMANHO_LOCAL + " caracteres.");
        }
    }

    // quantos dias faltam da data "hoje" até o evento (negativo se já passou)
    public long diasAteEvento(LocalDate hoje) {
        return ChronoUnit.DAYS.between(hoje, getData());
    }

    public TipoEvento getTipo() {
        return tipo;
    }

    public void setTipo(TipoEvento tipo) {
        this.tipo = tipo;
    }

    public String getLocal() {
        return local;
    }

    // em branco: sem local
    public void setLocal(String local) {
        this.local = local == null || local.isBlank() ? null : local.trim();
    }
}
