package com.allgenda.aplicacao.tatamebook.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Grupo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

// Grupo do TatameBook: uma turma de artes marciais, com os seus treinos, eventos e alunos (o professor é o dono).
// Além do que todo grupo tem (nome, descrição), a turma tem a modalidade (obrigatória), o nível (opcional) e
// quantas semanas de material o assistente usa (opcional; vazio = todo o material).
@Entity
@Table(name = "turmas")
public class Turma extends Grupo {

    public static final int SEMANAS_MINIMAS = 1;
    public static final int SEMANAS_MAXIMAS = 52;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidade", nullable = false)
    private Modalidade modalidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel")
    private Nivel nivel;

    // a janela do assistente, em semanas contadas a partir de hoje; nula: o assistente usa todo o material
    @Column(name = "semanas_do_assistente")
    private Integer semanasDoAssistente;

    // a turma aparece como "Jiu-jitsu · Turma da noite"
    @Override
    public String rotulo() {
        return modalidade == null ? getNome() : modalidade.getRotulo() + " · " + getNome();
    }

    // Validação da aplicação: o núcleo chama antes de gravar (ao criar e ao editar).
    @Override
    public void validarAplicacao() {
        if (modalidade == null) {
            throw new RequisicaoInvalidaException("A modalidade da turma é obrigatória: JIU_JITSU, JUDO, KARATE, "
                    + "MUAY_THAI, TAEKWONDO ou OUTRA.");
        }
        if (semanasDoAssistente != null
                && (semanasDoAssistente < SEMANAS_MINIMAS || semanasDoAssistente > SEMANAS_MAXIMAS)) {
            throw new RequisicaoInvalidaException("As semanas do assistente devem estar entre " + SEMANAS_MINIMAS
                    + " e " + SEMANAS_MAXIMAS + ".");
        }
    }

    public Modalidade getModalidade() {
        return modalidade;
    }

    public void setModalidade(Modalidade modalidade) {
        this.modalidade = modalidade;
    }

    public Nivel getNivel() {
        return nivel;
    }

    public void setNivel(Nivel nivel) {
        this.nivel = nivel;
    }

    public Integer getSemanasDoAssistente() {
        return semanasDoAssistente;
    }

    public void setSemanasDoAssistente(Integer semanasDoAssistente) {
        this.semanasDoAssistente = semanasDoAssistente;
    }
}
