package com.allgenda.aplicacao.allgenda.model;

import com.allgenda.framework.model.Encontro;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Encontro do AllGenda: uma aula da disciplina.
@Entity
@Table(name = "aulas")
public class Aula extends Encontro {

    // o resumo da aula é o tópico
    @Override
    public String resumo() {
        return getTopico();
    }
}
