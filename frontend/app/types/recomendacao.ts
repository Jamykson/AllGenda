// Recomendação de estudo (GET /api/disciplinas/{id}/recomendacoes). O backend decide o texto e a ação;
// encontroId, data e pergunta só vêm quando a ação usa.
export type AcaoSugerida = 'PERGUNTAR_AO_ASSISTENTE' | 'ABRIR_ENCONTRO' | 'CRIAR_ANOTACAO' | 'NENHUMA'

export interface Recomendacao {
  texto: string
  acao: AcaoSugerida
  encontroId: string | null
  data: string | null
  pergunta: string | null
}
