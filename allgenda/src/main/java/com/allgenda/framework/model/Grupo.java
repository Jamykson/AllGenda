package com.allgenda.framework.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

// Ponto fixo do framework: um grupo de pessoas que se reúnem em encontros, registram eventos e escrevem
// anotações. É abstrato: cada aplicação herda dele e cria a sua subclasse (no AllGenda, Disciplina), com os
// atributos e o comportamento que só ela tem. Herança JOINED: os campos comuns ficam em "grupos" e os da subclasse, na tabela dela.
@Entity
@Table(name = "grupos")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Grupo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "nome")
    private String nome;

    @Column(name = "descricao", length = 500)
    private String descricao;

    @OneToMany(mappedBy = "grupo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Encontro> encontros = new ArrayList<>();

    @OneToMany(mappedBy = "grupo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Evento> eventos = new ArrayList<>();

    // as tags são do grupo: excluí-lo apaga as tags junto
    @OneToMany(mappedBy = "grupo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tag> tags = new ArrayList<>();

    // Associação independente: persistência e remoção de participações são explícitas no serviço.
    @OneToMany(mappedBy = "grupo")
    private List<Participacao> participacoes = new ArrayList<>();

    // Gancho: como o grupo aparece em textos (assistente, recomendações). O padrão é o nome; a subclasse pode
    // sobrescrever (no AllGenda, a Disciplina junta o código e o nome).
    public String rotulo() {
        return nome;
    }

    // Gancho (Template Method): valida os atributos que só a subclasse tem. O núcleo chama este método ao criar
    // e ao editar, depois de validar o que é comum, e a subclasse lança RequisicaoInvalidaException (400) se
    // algo estiver inválido. O padrão não valida nada.
    public void validarAplicacao() {
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public List<Encontro> getEncontros() {
        return encontros;
    }

    public List<Evento> getEventos() {
        return eventos;
    }

    public List<Tag> getTags() {
        return tags;
    }

    public List<Participacao> getParticipacoes() {
        return participacoes;
    }

    // Mantém os dois lados da relação coerentes: a lista do grupo e o campo grupo da participação
    public void addParticipacao(Participacao participacao) {
        participacoes.add(participacao);
        participacao.setGrupo(this);
    }
}
