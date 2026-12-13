package com.allgenda.framework.acesso;

import java.util.Optional;

import com.allgenda.framework.model.PapelParticipacao;
import com.allgenda.framework.model.Participacao;
import com.allgenda.framework.model.StatusParticipacao;

// Participações prontas para os testes unitários do núcleo.
public final class ParticipacaoDeTeste {

    private ParticipacaoDeTeste() {
    }

    public static Participacao participacao(PapelParticipacao papel, StatusParticipacao status) {
        Participacao participacao = new Participacao();
        participacao.setPapel(papel);
        participacao.setStatus(status);
        return participacao;
    }

    // o que o repositório devolve para um membro com o convite aceito
    public static Optional<Participacao> membroAceito() {
        return Optional.of(participacao(PapelParticipacao.MEMBRO, StatusParticipacao.ACEITO));
    }
}
