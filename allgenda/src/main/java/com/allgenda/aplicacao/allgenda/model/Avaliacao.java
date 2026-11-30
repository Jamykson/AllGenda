package com.allgenda.aplicacao.allgenda.model;

import com.allgenda.framework.model.Evento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

// Evento do AllGenda: uma avaliação da disciplina, que é uma prova ou uma entrega (TipoAvaliacao).
@Entity
@Table(name = "avaliacoes")
public class Avaliacao extends Evento {

    // o tipo de avaliação: PROVA ou ENTREGA
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoAvaliacao tipo;

    public TipoAvaliacao getTipo() {
        return tipo;
    }

    public void setTipo(TipoAvaliacao tipo) {
        this.tipo = tipo;
    }
}
