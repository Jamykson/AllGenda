package com.allgenda.aplicacao.tatamebook.model;

// A arte marcial da turma. O rótulo é o nome como aparece nos textos (o rótulo da turma, o assistente).
public enum Modalidade {
    JIU_JITSU("Jiu-jitsu"),
    JUDO("Judô"),
    KARATE("Karatê"),
    MUAY_THAI("Muay thai"),
    TAEKWONDO("Taekwondo"),
    OUTRA("Outra");

    private final String rotulo;

    Modalidade(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
