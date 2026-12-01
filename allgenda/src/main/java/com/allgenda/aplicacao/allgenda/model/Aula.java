package com.allgenda.aplicacao.allgenda.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Encontro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Encontro do AllGenda: uma aula da disciplina. Além do que todo encontro tem (data, horário, cancelada),
// a aula tem um tópico e um local, os dois opcionais: nem sempre se sabe o tópico ou a sala ao marcar a aula.
@Entity
@Table(name = "aulas")
public class Aula extends Encontro {

    private static final int TAMANHO_MAXIMO = 255;

    @Column(name = "topico", length = TAMANHO_MAXIMO)
    private String topico;

    // onde a aula acontece (sala, laboratório, bloco); a disciplina pode ter aulas em lugares diferentes
    @Column(name = "local_aula", length = TAMANHO_MAXIMO)
    private String local;

    // o resumo da aula é o tópico; sem tópico, é vazio
    @Override
    public String resumo() {
        return topico == null ? "" : topico;
    }

    // Validação da aplicação: o núcleo chama antes de gravar (ao criar e ao editar).
    @Override
    public void validarAplicacao() {
        if (topico != null && topico.length() > TAMANHO_MAXIMO) {
            throw new RequisicaoInvalidaException("O tópico da aula deve ter no máximo " + TAMANHO_MAXIMO + " caracteres.");
        }
        if (local != null && local.length() > TAMANHO_MAXIMO) {
            throw new RequisicaoInvalidaException("O local da aula deve ter no máximo " + TAMANHO_MAXIMO + " caracteres.");
        }
    }

    public String getTopico() {
        return topico;
    }

    // texto em branco vira "sem tópico"
    public void setTopico(String topico) {
        this.topico = normalizar(topico);
    }

    public String getLocal() {
        return local;
    }

    // texto em branco vira "sem local"
    public void setLocal(String local) {
        this.local = normalizar(local);
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
