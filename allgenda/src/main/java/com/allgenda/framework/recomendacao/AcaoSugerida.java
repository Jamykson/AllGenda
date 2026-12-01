package com.allgenda.framework.recomendacao;

// O que o front faz quando a pessoa clica na recomendação.
public enum AcaoSugerida {
    // abre o assistente com a pergunta já escrita (a pessoa confirma o envio)
    PERGUNTAR_AO_ASSISTENTE,
    // abre o encontro indicado (encontroId)
    ABRIR_ENCONTRO,
    // abre a página do encontro indicado para escrever uma anotação
    CRIAR_ANOTACAO,
    // só informa; não há o que clicar
    NENHUMA
}
