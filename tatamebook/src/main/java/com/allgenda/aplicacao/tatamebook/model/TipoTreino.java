package com.allgenda.aplicacao.tatamebook.model;

// O que predominou no treino. O rótulo entra no resumo do treino ("Sparring · Passagem de guarda").
public enum TipoTreino {
    TECNICA("Técnica"),
    SPARRING("Sparring"),
    CONDICIONAMENTO("Condicionamento"),
    MISTO("Misto");

    private final String rotulo;

    TipoTreino(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
