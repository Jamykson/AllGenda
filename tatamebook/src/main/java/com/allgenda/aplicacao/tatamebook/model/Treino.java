package com.allgenda.aplicacao.tatamebook.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Encontro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

// Encontro do TatameBook: um treino da turma. Além do que todo encontro tem (data, horário, cancelado), o treino
// tem o tema (o assunto do dia, que dá nome ao treino), o tipo e o local, todos opcionais. Sem tema, o treino se
// chama "Treino": o professor não precisa dar um nome a cada aula. O tema repetido é o que as recomendações usam
// para lembrar o que foi anotado da última vez que a técnica foi treinada.
@Entity
@Table(name = "treinos")
public class Treino extends Encontro {

    public static final String TEMA_PADRAO = "Treino";
    private static final int TAMANHO_TEMA = 150;
    private static final int TAMANHO_LOCAL = 255;

    @Column(name = "tema", nullable = false, length = TAMANHO_TEMA)
    private String tema = TEMA_PADRAO;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo")
    private TipoTreino tipo;

    @Column(name = "local", length = TAMANHO_LOCAL)
    private String local;

    // "Sparring · Passagem de guarda" ou, sem tipo, só o tema
    @Override
    public String resumo() {
        return tipo == null ? tema : tipo.getRotulo() + " · " + tema;
    }

    // Validação da aplicação: o núcleo chama antes de gravar (ao criar e ao editar).
    @Override
    public void validarAplicacao() {
        if (tema.length() > TAMANHO_TEMA) {
            throw new RequisicaoInvalidaException("O tema do treino deve ter no máximo " + TAMANHO_TEMA + " caracteres.");
        }
        if (local != null && local.length() > TAMANHO_LOCAL) {
            throw new RequisicaoInvalidaException("O local do treino deve ter no máximo " + TAMANHO_LOCAL + " caracteres.");
        }
    }

    // o tema é o padrão quando não tem um de verdade? (o padrão não conta como tema repetido nas recomendações)
    public boolean temTemaPadrao() {
        return TEMA_PADRAO.equalsIgnoreCase(tema.strip());
    }

    public String getTema() {
        return tema;
    }

    // ausente ou em branco: volta ao tema padrão
    public void setTema(String tema) {
        this.tema = tema == null || tema.isBlank() ? TEMA_PADRAO : tema.trim();
    }

    public TipoTreino getTipo() {
        return tipo;
    }

    public void setTipo(TipoTreino tipo) {
        this.tipo = tipo;
    }

    public String getLocal() {
        return local;
    }

    // em branco: sem local
    public void setLocal(String local) {
        this.local = local == null || local.isBlank() ? null : local.trim();
    }
}
