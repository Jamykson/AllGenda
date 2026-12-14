package com.allgenda.aplicacao.rpgenda.dto.request;

// O PATCH substitui os três campos. descricao ausente ou em branco deixa a campanha sem descrição (máximo de
// 500 caracteres); sistema e tema são obrigatórios e, ausentes ou em branco, dão erro 400.
// O nome não muda por aqui: ele é só um apelido local do front.
public record CampanhaUpdateDTO(String descricao, String sistema, String tema) {}
