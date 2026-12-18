package com.allgenda.framework.assistente;

import java.time.LocalDate;

// O período do material que vai ao assistente: os encontros das últimas N semanas, contadas a partir de hoje, ou
// todo o material do grupo (semanas nulo). A pessoa escolhe a janela em cada pergunta; quando não escolhe, vale a
// janela padrão da aplicação (o gancho AssistenteBase.janelaPadrao). Fora da janela, o encontro em destaque e os
// itens em foco na conversa entram mesmo assim.
public record JanelaDoMaterial(Integer semanas) {

    public static final int SEMANAS_MINIMAS = 1;
    public static final int SEMANAS_MAXIMAS = 52;

    public static JanelaDoMaterial tudo() {
        return new JanelaDoMaterial(null);
    }

    public static JanelaDoMaterial ultimasSemanas(int semanas) {
        return new JanelaDoMaterial(semanas);
    }

    public boolean ehTudo() {
        return semanas == null;
    }

    public boolean valida() {
        return ehTudo() || (semanas >= SEMANAS_MINIMAS && semanas <= SEMANAS_MAXIMAS);
    }

    // a data do encontro mais antigo que entra; nula quando a janela é todo o material
    public LocalDate inicio(LocalDate hoje) {
        return ehTudo() ? null : hoje.minusWeeks(semanas);
    }
}
