// O evento do grupo: a avaliação do AllGenda, a sessão especial do RPGenda. O tipo e os campos extras (peso,
// duração estimada...) vêm do config da aplicação (config/aplicacoes/*.ts); por isso o tipo é um texto e há
// um índice aberto.
export type TipoAvaliacao = string

export interface Avaliacao {
  id: string
  descricao: string
  data: string
  tipo: TipoAvaliacao
  disciplinaId: string
  disciplinaNome: string
  [campoDaAplicacao: string]: unknown
}

export interface NovaAvaliacao {
  disciplinaId: string
  descricao: string
  data: string
  tipo: TipoAvaliacao
  [campoDaAplicacao: string]: unknown
}
