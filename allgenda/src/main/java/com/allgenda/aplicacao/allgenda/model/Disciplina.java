package com.allgenda.aplicacao.allgenda.model;

import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Grupo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

// Grupo do AllGenda: uma disciplina, com as suas aulas, avaliações e participantes.
// Além do que todo grupo tem (nome, descrição), a disciplina tem código, professor e semestre, todos obrigatórios.
@Entity
@Table(name = "disciplinas")
public class Disciplina extends Grupo {

    private static final int TAMANHO_CODIGO = 30;
    private static final int TAMANHO_PROFESSOR = 150;
    private static final int TAMANHO_SEMESTRE = 20;

    @Column(name = "codigo", nullable = false, length = TAMANHO_CODIGO)
    private String codigo;

    @Column(name = "professor", nullable = false, length = TAMANHO_PROFESSOR)
    private String professor;

    // por exemplo "2026.2"
    @Column(name = "semestre", nullable = false, length = TAMANHO_SEMESTRE)
    private String semestre;

    // a disciplina aparece como "código · nome", por exemplo "DIM0138 · Projeto Detalhado de Software"
    @Override
    public String rotulo() {
        return codigo + " · " + getNome();
    }

    // Validação da aplicação: o núcleo chama antes de gravar (ao criar e ao editar).
    @Override
    public void validarAplicacao() {
        exigir(codigo, "O código da disciplina", TAMANHO_CODIGO);
        exigir(professor, "O professor da disciplina", TAMANHO_PROFESSOR);
        exigir(semestre, "O semestre da disciplina", TAMANHO_SEMESTRE);
    }

    private static void exigir(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new RequisicaoInvalidaException(campo + " é obrigatório.");
        }
        if (valor.length() > maximo) {
            throw new RequisicaoInvalidaException(campo + " deve ter no máximo " + maximo + " caracteres.");
        }
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = aparar(codigo);
    }

    public String getProfessor() {
        return professor;
    }

    public void setProfessor(String professor) {
        this.professor = aparar(professor);
    }

    public String getSemestre() {
        return semestre;
    }

    public void setSemestre(String semestre) {
        this.semestre = aparar(semestre);
    }

    private static String aparar(String texto) {
        return texto == null ? null : texto.trim();
    }
}
