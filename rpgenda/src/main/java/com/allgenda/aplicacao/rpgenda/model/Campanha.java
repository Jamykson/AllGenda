package com.allgenda.aplicacao.rpgenda.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Grupo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Grupo do RPGenda: uma campanha, com as suas sessões, sessões especiais e participantes (o mestre é o dono).
// Além do que todo grupo tem (nome, descrição), a campanha tem o sistema de regras e o tema, os dois obrigatórios.
@Entity
@Table(name = "campanhas")
public class Campanha extends Grupo {

    private static final int TAMANHO_SISTEMA = 100;
    private static final int TAMANHO_TEMA = 150;

    // o sistema de regras, por exemplo "D&D 5e" ou "Tormenta20"
    @Column(name = "sistema", nullable = false, length = TAMANHO_SISTEMA)
    private String sistema;

    // o clima da história, por exemplo "Fantasia sombria" ou "Investigação em Arkham"
    @Column(name = "tema", nullable = false, length = TAMANHO_TEMA)
    private String tema;

    // Validação da aplicação: o núcleo chama antes de gravar (ao criar e ao editar).
    // O rótulo da campanha é o próprio nome, o padrão do núcleo, então não é sobrescrito aqui.
    @Override
    public void validarAplicacao() {
        exigir(sistema, "O sistema da campanha", TAMANHO_SISTEMA);
        exigir(tema, "O tema da campanha", TAMANHO_TEMA);
    }

    private static void exigir(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new RequisicaoInvalidaException(campo + " é obrigatório.");
        }
        if (valor.length() > maximo) {
            throw new RequisicaoInvalidaException(campo + " deve ter no máximo " + maximo + " caracteres.");
        }
    }

    public String getSistema() {
        return sistema;
    }

    public void setSistema(String sistema) {
        this.sistema = aparar(sistema);
    }

    public String getTema() {
        return tema;
    }

    public void setTema(String tema) {
        this.tema = aparar(tema);
    }

    private static String aparar(String texto) {
        return texto == null ? null : texto.trim();
    }
}
