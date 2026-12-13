package com.allgenda.framework.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;

// A regra de quando há encontro é a mesma do front (frontend/app/utils/recorrencia.ts).
class RecorrenciaTest {

    // 2026-10-19 é uma segunda-feira
    private static Recorrencia recorrencia(FrequenciaRecorrencia frequencia, DiaSemana... dias) {
        Recorrencia recorrencia = new Recorrencia();
        recorrencia.setDiasSemana(Set.of(dias));
        recorrencia.setDataInicio(LocalDate.of(2026, 10, 19));
        recorrencia.setDataFim(LocalDate.of(2026, 12, 14));
        recorrencia.setFrequencia(frequencia);
        return recorrencia;
    }

    @Test
    void semanalTemEncontroEmTodoDiaDaSemanaMarcadoDentroDoPeriodo() {
        Recorrencia r = recorrencia(FrequenciaRecorrencia.SEMANAL, DiaSemana.SEG, DiaSemana.QUA);

        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 19))).isTrue();   // segunda
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 21))).isTrue();   // quarta
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 26))).isTrue();   // segunda seguinte
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 20))).isFalse();  // terça: dia não marcado
        assertThat(r.ocorreEm(LocalDate.of(2026, 12, 14))).isTrue();   // último dia do período
    }

    @Test
    void foraDoPeriodoOuSemDataNaoTemEncontro() {
        Recorrencia r = recorrencia(FrequenciaRecorrencia.SEMANAL, DiaSemana.SEG);

        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 12))).isFalse();  // segunda antes do início
        assertThat(r.ocorreEm(LocalDate.of(2026, 12, 21))).isFalse();  // segunda depois do fim
        assertThat(r.ocorreEm(null)).isFalse();
        assertThat(new Recorrencia().ocorreEm(LocalDate.of(2026, 10, 19))).isFalse();
    }

    @Test
    void quinzenalTemEncontroUmaSemanaSimEOutraNao() {
        Recorrencia r = recorrencia(FrequenciaRecorrencia.QUINZENAL, DiaSemana.SEG);

        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 19))).isTrue();   // semana 0
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 26))).isFalse();  // semana 1
        assertThat(r.ocorreEm(LocalDate.of(2026, 11, 2))).isTrue();    // semana 2
        assertThat(r.ocorreEm(LocalDate.of(2026, 11, 9))).isFalse();   // semana 3
        assertThat(r.ocorreEm(LocalDate.of(2026, 11, 16))).isTrue();   // semana 4
    }

    @Test
    void naQuinzenalAsSemanasComecamNoDomingoDaDataDeInicio() {
        // início numa quarta (2026-10-21): a semana 0 vai do domingo 18/10 ao sábado 24/10
        Recorrencia r = recorrencia(FrequenciaRecorrencia.QUINZENAL, DiaSemana.QUA, DiaSemana.SEX, DiaSemana.DOM);
        r.setDataInicio(LocalDate.of(2026, 10, 21));

        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 21))).isTrue();   // quarta, semana 0
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 23))).isTrue();   // sexta, semana 0
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 25))).isFalse();  // domingo, começa a semana 1
        assertThat(r.ocorreEm(LocalDate.of(2026, 10, 28))).isFalse();  // quarta, semana 1
        assertThat(r.ocorreEm(LocalDate.of(2026, 11, 1))).isTrue();    // domingo, começa a semana 2
        assertThat(r.ocorreEm(LocalDate.of(2026, 11, 4))).isTrue();    // quarta, semana 2
    }
}
