package com.allgenda.aplicacao.tatamebook.model;

// O tipo do evento da turma. O rótulo entra nos textos das recomendações. SEM_TREINO (feriado, recesso) é só
// informativo: não muda a recorrência nem as recomendações.
public enum TipoEvento {
    EXAME_DE_GRADUACAO("Exame de graduação"),
    CAMPEONATO("Campeonato"),
    SEMINARIO("Seminário"),
    TREINO_ABERTO("Treino aberto"),
    INTERCAMBIO("Intercâmbio"),
    FESTIVAL_INTERNO("Festival interno"),
    APRESENTACAO("Apresentação"),
    SEM_TREINO("Dia sem treino"),
    OUTRO("Evento");

    private final String rotulo;

    TipoEvento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
