package com.allgenda.aplicacao.tatamebook.model;

import com.allgenda.framework.assistente.JanelaDoMaterial;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Grupo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

// Grupo do TatameBook: uma turma de artes marciais, com os seus treinos, eventos e alunos (o professor é o dono).
// Além do que todo grupo tem (nome, descrição), a turma tem a modalidade (obrigatória), o nível (opcional) e
// quantas semanas de material o assistente usa por padrão (opcional; vazio = todo o material; o aluno pode
// escolher outro período em cada pergunta).
@Entity
@Table(name = "turmas")
public class Turma extends Grupo {

    public static final int SEMANAS_MINIMAS = JanelaDoMaterial.SEMANAS_MINIMAS;
    public static final int SEMANAS_MAXIMAS = JanelaDoMaterial.SEMANAS_MAXIMAS;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidade", nullable = false)
    private Modalidade modalidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel")
    private Nivel nivel;

    // a janela padrão do assistente, em semanas contadas a partir de hoje; nula: todo o material. É o ponto de
    // partida: em cada pergunta o aluno pode pedir mais ou menos semanas (veja AssistenteParceiroDeTreino)
    @Column(name = "semanas_padrao_do_assistente")
    private Integer semanasPadraoDoAssistente;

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
        if (semanasPadraoDoAssistente != null
                && (semanasPadraoDoAssistente < SEMANAS_MINIMAS || semanasPadraoDoAssistente > SEMANAS_MAXIMAS)) {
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

    public Integer getSemanasPadraoDoAssistente() {
        return semanasPadraoDoAssistente;
    }

    public void setSemanasPadraoDoAssistente(Integer semanasPadraoDoAssistente) {
        this.semanasPadraoDoAssistente = semanasPadraoDoAssistente;
    }
}
