package com.allgenda.framework.recomendacao;

import java.time.LocalDate;
import java.util.UUID;

// Uma sugestão para a pessoa. Os campos opcionais ficam nulos quando não se aplicam:
// encontroId (para ABRIR_ENCONTRO, ou o encontro a que a sugestão se refere), data (a data a que a sugestão se refere; no caso de um
// encontro que ainda não existe, é a data em que o dono pode criá-lo) e pergunta (para PERGUNTAR_AO_ASSISTENTE).
public record Recomendacao(String texto, AcaoSugerida acao, UUID encontroId, LocalDate data, String pergunta) {
}
