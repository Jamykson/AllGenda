package com.allgenda.aplicacao.allgenda.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

// Evento do AllGenda: uma avaliação da disciplina, que é uma prova ou uma entrega (TipoAvaliacao).
@Entity
@Table(name = "avaliacoes")
public class Avaliacao extends Evento {

    // o tipo de avaliação: PROVA ou ENTREGA
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAvaliacao tipo;

    // quanto a avaliação vale, de 0 a 100 (por cento da nota); opcional, porque nem sempre se sabe
    @Column(name = "peso")
    private Integer peso;

    // Validação da aplicação: o núcleo chama antes de gravar.
    @Override
    public void validarAplicacao() {
        if (peso != null && (peso < 0 || peso > 100)) {
            throw new RequisicaoInvalidaException("O peso da avaliação deve estar entre 0 e 100.");
        }
    }

    // quantos dias faltam da data "hoje" até a avaliação (negativo se já passou)
    public long diasAteAvaliacao(LocalDate hoje) {
        return ChronoUnit.DAYS.between(hoje, getData());
    }

    public Integer getPeso() {
        return peso;
    }

    public void setPeso(Integer peso) {
        this.peso = peso;
    }

    public TipoAvaliacao getTipo() {
        return tipo;
    }

    public void setTipo(TipoAvaliacao tipo) {
        this.tipo = tipo;
    }
}
