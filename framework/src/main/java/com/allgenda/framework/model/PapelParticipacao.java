package com.allgenda.framework.model;

// Papel de uma pessoa num grupo. Quem cria o grupo é o DONO; quem entra por convite é MEMBRO.
// Só o dono cria, edita, cancela e exclui encontros e eventos, convida, remove participantes,
// define a recorrência e edita ou exclui o grupo. O membro vê o conteúdo, anota e usa o assistente.
public enum PapelParticipacao {
    DONO,
    MEMBRO
}
