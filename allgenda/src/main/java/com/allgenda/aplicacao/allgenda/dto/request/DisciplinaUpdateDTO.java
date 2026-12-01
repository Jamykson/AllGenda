package com.allgenda.aplicacao.allgenda.dto.request;

// O PATCH substitui os quatro campos. descricao ausente ou em branco deixa a disciplina sem descrição (máximo de
// 500 caracteres); codigo, professor e semestre são obrigatórios e, ausentes ou em branco, dão erro 400.
// O nome não muda por aqui: ele é só um apelido local do front.
public record DisciplinaUpdateDTO(String descricao, String codigo, String professor, String semestre) {}
