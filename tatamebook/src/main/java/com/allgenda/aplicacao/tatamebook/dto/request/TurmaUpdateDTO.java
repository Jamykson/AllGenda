package com.allgenda.aplicacao.tatamebook.dto.request;

import com.allgenda.aplicacao.tatamebook.model.Modalidade;
import com.allgenda.aplicacao.tatamebook.model.Nivel;

// O PATCH substitui todos os campos: o que vier ausente fica vazio. descricao em branco deixa a turma sem
// descrição; modalidade é obrigatória (ausente: erro 400); nivel e semanasPadraoDoAssistente ausentes limpam o valor.
// O nome não muda por aqui: ele é só um apelido local do front.
public record TurmaUpdateDTO(String descricao, Modalidade modalidade, Nivel nivel, Integer semanasPadraoDoAssistente) {}
