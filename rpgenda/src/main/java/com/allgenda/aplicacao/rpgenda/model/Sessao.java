package com.allgenda.aplicacao.rpgenda.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Encontro;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

// Encontro do RPGenda: uma sessão comum da campanha. Além do que todo encontro tem (data, horário, cancelada),
// a sessão tem título, modalidade e arco, os três obrigatórios. O arco agrupa as sessões de um mesmo trecho da
// história: é por ele que o cronista (assistente) separa o que lembrar e que as recomendações resumem um arco.
@Entity
@Table(name = "sessoes")
public class Sessao extends Encontro {

    private static final int TAMANHO_TITULO = 150;
    private static final int TAMANHO_ARCO = 100;

    @Column(name = "titulo", nullable = false, length = TAMANHO_TITULO)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidade", nullable = false)
    private Modalidade modalidade;

    @Column(name = "arco", nullable = false, length = TAMANHO_ARCO)
    private String arco;

    // o resumo da sessão é "título · arco", o texto que o núcleo mostra para o encontro (no calendário, por exemplo)
    @Override
    public String resumo() {
        return titulo + " · " + arco;
    }

    // Validação da aplicação: o núcleo chama antes de gravar (ao criar e ao editar).
    @Override
    public void validarAplicacao() {
        exigir(titulo, "O título da sessão", TAMANHO_TITULO);
        exigir(arco, "O arco da sessão", TAMANHO_ARCO);
        if (modalidade == null) {
            throw new RequisicaoInvalidaException("A modalidade da sessão é obrigatória: PRESENCIAL ou ONLINE.");
        }
    }

    private static void exigir(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new RequisicaoInvalidaException(campo + " é obrigatório.");
        }
        if (valor.length() > maximo) {
            throw new RequisicaoInvalidaException(campo + " deve ter no máximo " + maximo + " caracteres.");
        }
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = aparar(titulo);
    }

    public Modalidade getModalidade() {
        return modalidade;
    }

    public void setModalidade(Modalidade modalidade) {
        this.modalidade = modalidade;
    }

    public String getArco() {
        return arco;
    }

    public void setArco(String arco) {
        this.arco = aparar(arco);
    }

    private static String aparar(String texto) {
        return texto == null ? null : texto.trim();
    }
}
