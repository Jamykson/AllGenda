package com.allgenda.aplicacao.rpgenda.dto.request;

import java.util.List;
import java.util.UUID;

// A conversa com o assistente da campanha, inteira: o servidor não guarda o histórico, então o cliente
// reenvia as mensagens anteriores a cada pergunta. Começa e termina com uma mensagem do usuário.
// janela (opcional): o período do material desta pergunta. {"semanas": 4} são as últimas 4 semanas;
// {"semanas": null} (ou {}) é todo o material; sem "janela", vale o padrão da aplicação.
public record PerguntaAssistenteDTO(List<Mensagem> mensagens, Janela janela) {

    public enum Papel { USUARIO, ASSISTENTE }

    public enum TipoFoco { ANOTACAO, IMAGEM }

    // foco: a anotação ou a imagem da sessão sobre a qual o usuário pergunta (opcional)
    public record Mensagem(Papel papel, String texto, Foco foco) {}

    public record Foco(TipoFoco tipo, UUID id) {}

    public record Janela(Integer semanas) {}
}
