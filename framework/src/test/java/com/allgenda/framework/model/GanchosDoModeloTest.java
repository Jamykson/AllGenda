package com.allgenda.framework.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.allgenda.framework.exception.RequisicaoInvalidaException;

// Os ganchos do núcleo têm um comportamento padrão; a subclasse da aplicação pode sobrescrevê-los.
class GanchosDoModeloTest {

    static class GrupoPadrao extends Grupo {
    }

    static class EncontroPadrao extends Encontro {
    }

    static class EventoPadrao extends Evento {
    }

    static class GrupoComCodigo extends Grupo {
        @Override
        public String rotulo() {
            return "COD1 · " + getNome();
        }

        @Override
        public void validarAplicacao() {
            if (getNome().length() > 5) {
                throw new RequisicaoInvalidaException("Nome longo demais.");
            }
        }
    }

    static class EncontroComResumo extends Encontro {
        @Override
        public String resumo() {
            return "Capítulo 1";
        }
    }

    @Test
    void oRotuloPadraoDoGrupoEOSeuNome() {
        Grupo grupo = new GrupoPadrao();
        grupo.setNome("Física");

        assertThat(grupo.rotulo()).isEqualTo("Física");
    }

    @Test
    void aSubclasseSobrescreveORotulo() {
        Grupo grupo = new GrupoComCodigo();
        grupo.setNome("Física");

        assertThat(grupo.rotulo()).isEqualTo("COD1 · Física");
    }

    @Test
    void oResumoPadraoDoEncontroEVazio() {
        assertThat(new EncontroPadrao().resumo()).isEmpty();
        assertThat(new EncontroComResumo().resumo()).isEqualTo("Capítulo 1");
    }

    @Test
    void aValidacaoPadraoNaoRejeitaNada() {
        assertThatCode(() -> new GrupoPadrao().validarAplicacao()).doesNotThrowAnyException();
        assertThatCode(() -> new EncontroPadrao().validarAplicacao()).doesNotThrowAnyException();
        assertThatCode(() -> new EventoPadrao().validarAplicacao()).doesNotThrowAnyException();
    }

    @Test
    void aSubclasseRejeitaOQueEInvalidoParaEla() {
        Grupo grupo = new GrupoComCodigo();
        grupo.setNome("Nome muito longo");

        assertThatThrownBy(grupo::validarAplicacao).isInstanceOf(RequisicaoInvalidaException.class);
    }
}
